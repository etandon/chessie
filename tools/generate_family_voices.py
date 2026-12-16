#!/usr/bin/env python3
"""Generate bundled Eshan and Akshara voice clips for Chessie via the ElevenLabs CLI.

Uses the authenticated `elevenlabs` CLI (macOS Keychain OAuth; no API keys stored in repo),
normalizes every clip to -16 LUFS mono 44.1 kHz 48 kbps MP3, verifies clean decode with
ffmpeg, and writes atomically to `app/src/main/assets/voice/<voice>/<sha256>.mp3`.

Usage:
  python3 chessie/tools/generate_family_voices.py --workers 4
  python3 chessie/tools/generate_family_voices.py --verify
"""

from __future__ import annotations

import argparse
import concurrent.futures
import json
import os
import subprocess
import sys
import tempfile
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
INVENTORY_PATH = ROOT / "tools" / "voice_inventory.json"
VOICE_DIR = ROOT / "app" / "src" / "main" / "assets" / "voice"

VOICES = {
    "eshan": "2Bek80a333rtbAznaDaC",
    "akshara": "aIJPH7rAblwzFztVmhbK",
}

MODEL_ID = "eleven_multilingual_v2"
STABILITY = "0.55"
SIMILARITY_BOOST = "0.75"
SPEED = "0.94"
BITRATE = "48k"
HARD_CAP_BYTES = 8 * 1024 * 1024


def generate_one(voice_name: str, voice_id: str, text: str, sha256: str, force: bool) -> tuple[str, str, int]:
    out_dir = VOICE_DIR / voice_name
    out_dir.mkdir(parents=True, exist_ok=True)
    dest = out_dir / f"{sha256}.mp3"
    if dest.is_file() and dest.stat().st_size > 0 and not force:
        return (voice_name, sha256, dest.stat().st_size)

    last_err = None
    for attempt in range(1, 5):
        with tempfile.TemporaryDirectory(prefix="chessie-voice-") as tmp:
            raw_path = Path(tmp) / "raw.mp3"
            part_path = out_dir / f".{sha256}.mp3.part"
            try:
                res = subprocess.run(
                    [
                        "elevenlabs",
                        "text-to-speech",
                        "convert",
                        "--voice-id",
                        voice_id,
                        "--model-id",
                        MODEL_ID,
                        "--output-format",
                        "mp3_44100_128",
                        "--voice-settings.stability",
                        STABILITY,
                        "--voice-settings.similarity-boost",
                        SIMILARITY_BOOST,
                        "--voice-settings.speed",
                        SPEED,
                        "--text",
                        text,
                        "-o",
                        str(raw_path),
                    ],
                    capture_output=True,
                    text=True,
                    timeout=60,
                )
                if res.returncode != 0 or not raw_path.is_file() or raw_path.stat().st_size == 0:
                    raise RuntimeError(f"CLI failed (rc={res.returncode}): {res.stderr.strip() or res.stdout.strip()}")

                # Normalize loudness and transcode to mono 44.1 kHz 48 kbps CBR MP3.
                ff = subprocess.run(
                    [
                        "ffmpeg",
                        "-nostdin",
                        "-y",
                        "-v",
                        "error",
                        "-i",
                        str(raw_path),
                        "-af",
                        "loudnorm=I=-16:TP=-1.5:LRA=7",
                        "-ac",
                        "1",
                        "-ar",
                        "44100",
                        "-b:a",
                        BITRATE,
                        "-write_xing",
                        "0",
                        "-f",
                        "mp3",
                        str(part_path),
                    ],
                    capture_output=True,
                    text=True,
                    timeout=30,
                )
                if ff.returncode != 0 or not part_path.is_file() or part_path.stat().st_size == 0:
                    raise RuntimeError(f"ffmpeg normalize failed: {ff.stderr.strip()}")

                # Verify clean decode.
                dec = subprocess.run(
                    ["ffmpeg", "-nostdin", "-v", "error", "-xerror", "-f", "mp3", "-i", str(part_path), "-f", "null", "-"],
                    capture_output=True,
                    text=True,
                    timeout=30,
                )
                if dec.returncode != 0:
                    raise RuntimeError(f"ffmpeg decode verify failed: {dec.stderr.strip()}")

                part_path.replace(dest)
                return (voice_name, sha256, dest.stat().st_size)
            except Exception as exc:
                last_err = exc
                if part_path.exists():
                    part_path.unlink(missing_ok=True)
                time.sleep(1.5 * attempt)

    raise RuntimeError(f"Failed {voice_name}/{sha256} ({text!r}): {last_err}")


def verify(inventory: list[dict], voices: list[str]) -> int:
    expected = {e["sha256"] + ".mp3" for e in inventory}
    root_orphans = [p.name for p in VOICE_DIR.iterdir() if p.is_file() and not p.name.startswith(".")]
    total_bytes = 0
    ok = True
    if root_orphans:
        print(f"FAIL: {len(root_orphans)} root orphan files in {VOICE_DIR}")
        ok = False
    for voice in voices:
        vdir = VOICE_DIR / voice
        if not vdir.is_dir():
            print(f"FAIL: missing directory {vdir}")
            ok = False
            continue
        files = {p.name: p.stat().st_size for p in vdir.iterdir() if p.is_file() and not p.name.startswith(".")}
        missing = expected - set(files)
        orphans = set(files) - expected
        empty = [k for k, sz in files.items() if sz <= 0]
        vbytes = sum(files.values())
        total_bytes += vbytes
        print(
            f"voice={voice} present={len(files)}/{len(expected)} missing={len(missing)} "
            f"orphans={len(orphans)} empty={len(empty)} mb={vbytes / (1024 * 1024):.3f}"
        )
        if missing or orphans or empty:
            ok = False
    print(f"total_bytes={total_bytes} total_mb={total_bytes / (1024 * 1024):.3f} cap_mb=8.000")
    if total_bytes > HARD_CAP_BYTES:
        print("FAIL: exceeds 8 MB cap")
        ok = False
    print("PASS" if ok else "FAIL")
    return 0 if ok else 1


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--voices", nargs="+", choices=list(VOICES.keys()), default=list(VOICES.keys()))
    parser.add_argument("--workers", type=int, default=4)
    parser.add_argument("--force", action="store_true")
    parser.add_argument("--verify", action="store_true")
    args = parser.parse_args()

    inventory = json.loads(INVENTORY_PATH.read_text(encoding="utf-8"))
    if args.verify:
        return verify(inventory, args.voices)

    # Clean up legacy root-level Jade clips.
    removed = 0
    for p in VOICE_DIR.iterdir():
        if p.is_file() and p.suffix == ".mp3":
            p.unlink()
            removed += 1
    if removed:
        print(f"Removed {removed} legacy Jade root clips.", flush=True)

    tasks = [
        (voice_name, VOICES[voice_name], entry["text"], entry["sha256"])
        for voice_name in args.voices
        for entry in inventory
    ]
    total = len(tasks)
    done = 0
    print(f"Generating {total} clips ({', '.join(args.voices)}) with {args.workers} workers...", flush=True)

    with concurrent.futures.ThreadPoolExecutor(max_workers=args.workers) as pool:
        futures = [
            pool.submit(generate_one, v, vid, text, sha, args.force)
            for (v, vid, text, sha) in tasks
        ]
        for fut in concurrent.futures.as_completed(futures):
            fut.result()
            done += 1
            if done % 25 == 0 or done == total:
                print(f"Progress: {done}/{total}", flush=True)

    return verify(inventory, args.voices)


if __name__ == "__main__":
    sys.exit(main())
