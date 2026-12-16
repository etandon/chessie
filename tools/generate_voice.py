#!/usr/bin/env python3
"""Generate and verify Chessie's bundled offline voice clips.

The API key is read ONLY from the ELEVENLABS_API_KEY environment variable for
--generate and --audition. It is never accepted as an argument, read from a
file, printed, or included in errors. Default mode is an offline dry run.

Usage:
  python3 tools/generate_voice.py                 # dry run (offline)
  python3 tools/generate_voice.py --verify        # inventory <-> assets check
  python3 tools/generate_voice.py --write-inventory
  ELEVENLABS_API_KEY=... python3 tools/generate_voice.py --audition
  ELEVENLABS_API_KEY=... python3 tools/generate_voice.py --generate [--workers 2] [--force]
"""

from __future__ import annotations

import argparse
import concurrent.futures
import hashlib
import json
import math
import os
import random
import re
import shutil
import socket
import subprocess
import sys
import tempfile
import time
import urllib.error
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
PUZZLES_PATH = ROOT / "app" / "src" / "main" / "assets" / "puzzles" / "puzzles.json"
INVENTORY_PATH = ROOT / "tools" / "voice_inventory.json"
VOICE_DIR = ROOT / "app" / "src" / "main" / "assets" / "voice"
AUDITION_DIR = ROOT / "sprints" / "sprint-12-voice" / "evidence" / "audition"

# Chosen voice configuration (IDs are config, not secrets; no key ever lives here).
VOICE_NAME = "Jade"
VOICE_ID = "g7LVvkPWALzPxOQbF6OE"
VOICE_MODEL = "eleven_multilingual_v2"
VOICE_SETTINGS = {
    "stability": 0.50,
    "similarity_boost": 0.80,
    "style": 0.0,
    "use_speaker_boost": True,
    "speed": 0.94,
}
REQUEST_OUTPUT_FORMAT = "mp3_44100_128"
TARGET_LUFS = -16.0
TARGET_TP = -1.5
TARGET_LRA = 7
MIN_CLIP_SECONDS = 0.2
MAX_CLIP_SECONDS = 15.0
MAX_INTRO_SECONDS = 9.0
HARD_CAP_BYTES = 8 * 1024 * 1024
TARGET_BYTES = 6 * 1024 * 1024
MAX_LEADING_SILENCE = 0.25
MAX_TRAILING_SILENCE = 0.80

AUDITION_VOICES = [
    ("jade", "g7LVvkPWALzPxOQbF6OE"),
    ("darian", "gOupLcAkjEnguROwi4oS"),
    ("akshara", "aIJPH7rAblwzFztVmhbK"),
]
AUDITION_HERO_LINES = [
    ("checkmate-three-stars", "Checkmate! You got three stars! Yay! Super job!"),
    ("trap-king", "Trap the black king in one move!"),
    ("queen-traps", "The queen traps the king. Checkmate! No way out!"),
]

# Mirrors SpeechLines.kt / PieceIntro.kt / ReviewLogic.kt (VoiceInventoryTest enforces drift).
LESSON_SPOKEN = [
    "Pawns march forward one square. They take diagonally!",
    "The knight jumps in an L. Two squares, then one to the side!",
    "Bishops zoom along the diagonals. They stay on one color!",
    "Rooks roll in straight lines. Across, or up and down!",
    "The queen slides straight or diagonally. She is super fast!",
    "The king takes one small step in any direction. Careful!",
    "Your king is in check! Move away, block the checker, or take it.",
    "Checkmate! The king is in check and has no escape. You win!",
    "Look for a free piece, a fork, or a back-rank mate!",
]
INTRO_TEXTS = set(LESSON_SPOKEN)

STATIC_LINES = [
    "Let's play!",
    "Hi! I'm Chessie. Let's play!",
    "Hmm. Try another square.",
    "Almost! Look for a trick.",
    "Almost! The king got away. Look for a check.",
    "Tomorrow has a new puzzle!",
    "Finish the one before!",
    "Trap the black king in one move!",
    "Your king is in check! Find a safe move.",
]
SPOKEN_PRAISES = [
    "Yay! Super job!",
    "High five! Great job!",
    "Wow! Look at you go!",
]
SOLVE_TITLES = ["Checkmate!", "Safe king!", "Tricky trick!", "You did it!"]


class VoiceError(RuntimeError):
    pass


class FatalVoiceError(VoiceError):
    pass


class AudioValidationError(VoiceError):
    pass


# ---------------------------------------------------------------------------
# Copy / inventory


def sha256_text(text: str) -> str:
    return hashlib.sha256(text.encode("utf-8")).hexdigest()


def clip_filename(sha: str) -> str:
    return f"{sha}.mp3"


def _ones() -> list[str]:
    return [
        "zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine",
        "ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen",
        "seventeen", "eighteen", "nineteen",
    ]


def number_words(n: int) -> str:
    if not 0 <= n <= 99:
        raise ValueError(f"numberWords supports 0..99, got {n}")
    ones = _ones()
    if n < 20:
        return ones[n]
    tens = ["", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety"]
    word = tens[n // 10]
    rem = n % 10
    return word if rem == 0 else f"{word}-{ones[rem]}"


def star_count_text(stars: int) -> str:
    if stars <= 0:
        return "You have zero stars!"
    if stars == 1:
        return "You have one star!"
    if stars <= 99:
        return f"You have {number_words(stars)} stars!"
    return "You have so many stars!"


def puzzle_number_text(n: int) -> str:
    n = min(50, max(1, n))
    return f"Puzzle {number_words(n)}!"


def escape_text(n: int) -> str:
    n = min(5, max(0, n))
    return f"Escape {number_words(n)} of five safe kings first!"


def celebration_text(title: str, stars: int, praise: str) -> str:
    stars = min(99, max(0, stars))
    star_word = "star" if stars == 1 else "stars"
    return f"{title} You got {number_words(stars)} {star_word}! {praise}"


def _piece_name(piece: object) -> str:
    name = "pawn" if piece is None else str(piece)
    known = {"pawn", "knight", "bishop", "rook", "queen", "king"}
    lowered = name.lower()
    if lowered in known:
        return lowered
    return name.strip() or "piece"


def build_inventory_texts() -> set[str]:
    data = json.loads(PUZZLES_PATH.read_text(encoding="utf-8"))
    packs = data["packs"]
    puzzles = [puzzle for pack in packs for puzzle in pack["puzzles"]]
    texts: set[str] = set()

    for puzzle in puzzles:
        kind = puzzle["kind"]
        if kind == "mate1":
            texts.add("Trap the black king in one move!")
        elif kind == "check":
            texts.add("Your king is in check! Find a safe move.")
        else:
            texts.add(puzzle["instruction"])
        texts.add(puzzle["hint"])

        explanation = str(puzzle.get("explanation") or "").strip()
        if kind == "mate1":
            if not explanation:
                texts.add("You solved it! Great job!")
            elif "no way out" in explanation.lower() or "no escape" in explanation.lower():
                texts.add(explanation)
            else:
                texts.add(f"{explanation} No way out!")
        elif kind == "tactic":
            texts.add(explanation if explanation else "You solved it! Great job!")
        elif kind == "check":
            texts.add("Safe! Your king is out of check.")
        elif kind == "capture":
            texts.add(f"You found every piece the {_piece_name(puzzle.get('piece'))} can take!")
        elif kind == "maze":
            texts.add(f"You walked the {_piece_name(puzzle.get('piece'))} to the star!")

    for pack in packs:
        texts.add(pack["title"])
    texts.update(LESSON_SPOKEN)
    texts.update(STATIC_LINES)

    for title in SOLVE_TITLES:
        for stars in (1, 2, 3):
            for praise in SPOKEN_PRAISES:
                texts.add(celebration_text(title, stars, praise))
    for stars in range(0, 100):
        texts.add(star_count_text(stars))
    texts.add(star_count_text(100))
    for n in range(1, 51):
        texts.add(puzzle_number_text(n))
    for n in range(0, 6):
        texts.add(escape_text(n))
    return texts


def write_inventory() -> list[dict]:
    texts = sorted(build_inventory_texts())
    inventory = [{"text": text, "sha256": sha256_text(text)} for text in texts]
    INVENTORY_PATH.parent.mkdir(parents=True, exist_ok=True)
    INVENTORY_PATH.write_text(
        json.dumps(inventory, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8",
    )
    return inventory


def load_inventory() -> list[dict]:
    try:
        raw = json.loads(INVENTORY_PATH.read_text(encoding="utf-8"))
    except Exception as exc:  # noqa: BLE001 - clear error for missing/corrupt inventory
        raise VoiceError(f"Could not read {INVENTORY_PATH}: {exc}") from exc
    if not isinstance(raw, list):
        raise VoiceError("voice_inventory.json must be a JSON array")
    entries: list[dict] = []
    seen_texts: set[str] = set()
    seen_hashes: set[str] = set()
    for index, item in enumerate(raw):
        if not isinstance(item, dict) or set(item.keys()) != {"text", "sha256"}:
            raise VoiceError(f"inventory entry {index} must have exactly text and sha256")
        text = item["text"]
        sha = item["sha256"]
        if not isinstance(text, str) or not text.strip():
            raise VoiceError(f"inventory entry {index} has blank text")
        if not isinstance(sha, str) or not re.fullmatch(r"[0-9a-f]{64}", sha):
            raise VoiceError(f"inventory entry {index} has invalid sha256")
        if sha != sha256_text(text):
            raise VoiceError(f"inventory hash mismatch for text at entry {index}: {sha}")
        if text in seen_texts:
            raise VoiceError(f"duplicate inventory text at entry {index}")
        if sha in seen_hashes:
            raise VoiceError(f"duplicate inventory hash at entry {index}")
        seen_texts.add(text)
        seen_hashes.add(sha)
        entries.append({"text": text, "sha256": sha})
    return entries


def entry_max_seconds(text: str) -> float:
    return MAX_INTRO_SECONDS if text in INTRO_TEXTS else MAX_CLIP_SECONDS


# ---------------------------------------------------------------------------
# Audio processing / validation


def _run(cmd: list[str], timeout: int = 180) -> subprocess.CompletedProcess:
    return subprocess.run(cmd, capture_output=True, text=True, timeout=timeout)


def _ffprobe_json(path: Path) -> dict:
    proc = _run([
        "ffprobe", "-v", "error", "-show_streams", "-show_format", "-of", "json", str(path)
    ], timeout=60)
    if proc.returncode != 0:
        raise AudioValidationError(f"ffprobe failed: {proc.stderr.strip()[:200]}")
    try:
        return json.loads(proc.stdout)
    except json.JSONDecodeError as exc:
        raise AudioValidationError(f"ffprobe returned invalid json: {exc}") from exc


def _loudnorm_measure(path: Path) -> dict:
    filter_spec = f"loudnorm=I={TARGET_LUFS:g}:TP={TARGET_TP:g}:LRA={TARGET_LRA}:print_format=json"
    proc = _run([
        "ffmpeg", "-hide_banner", "-nostats", "-i", str(path),
        "-af", filter_spec, "-f", "null", "-",
    ])
    if proc.returncode != 0:
        raise AudioValidationError(f"loudness analysis failed: {proc.stderr.strip()[:200]}")
    text = proc.stderr
    start = text.rfind("{")
    end = text.find("}", start)
    if start < 0 or end < 0:
        raise AudioValidationError("loudness analysis produced no JSON block")
    try:
        parsed = json.loads(text[start:end + 1])
        return {
            "i": float(parsed["input_i"]),
            "tp": float(parsed["input_tp"]),
            "lra": float(parsed["input_lra"]),
            "threshold": float(parsed["input_thresh"]),
            "offset": float(parsed["target_offset"]),
        }
    except (KeyError, ValueError, json.JSONDecodeError) as exc:
        raise AudioValidationError(f"loudness analysis parse failed: {exc}") from exc


def _silence_metrics(path: Path, duration: float) -> dict:
    proc = _run([
        "ffmpeg", "-hide_banner", "-nostats", "-i", str(path),
        "-af", "silencedetect=noise=-45dB:d=0.12", "-f", "null", "-",
    ])
    if proc.returncode != 0:
        raise AudioValidationError(f"silence analysis failed: {proc.stderr.strip()[:200]}")
    events = re.findall(r"silence_(start|end):\s*(-?[0-9.]+)", proc.stderr)
    intervals: list[tuple[float, float]] = []
    open_start: float | None = None
    for kind, value in events:
        stamp = max(0.0, float(value))
        if kind == "start":
            open_start = stamp
        elif open_start is not None:
            intervals.append((open_start, stamp))
            open_start = None
    if open_start is not None:
        intervals.append((open_start, duration))
    leading = 0.0
    trailing = 0.0
    if intervals:
        if intervals[0][0] <= 0.05:
            leading = max(0.0, min(intervals[0][1], duration))
        if intervals[-1][1] >= duration - 0.08:
            trailing = max(0.0, min(duration - intervals[-1][0], duration))
    internal = [b - a for a, b in intervals[1:-1]] if len(intervals) > 2 else []
    return {
        "leading": leading,
        "trailing": trailing,
        "max_internal": max(internal) if internal else 0.0,
    }


def validate_clip(path: Path, max_seconds: float) -> dict:
    if not path.is_file() or path.stat().st_size <= 0:
        raise AudioValidationError(f"missing/empty clip: {path.name}")
    probe = _ffprobe_json(path)
    streams = probe.get("streams") or []
    fmt = probe.get("format") or {}
    if not streams:
        raise AudioValidationError("no audio stream")
    stream = streams[0]
    if "mp3" not in str(fmt.get("format_name", "")):
        raise AudioValidationError(f"format is not mp3: {fmt.get('format_name')}")
    if stream.get("codec_name") != "mp3":
        raise AudioValidationError(f"codec is not mp3: {stream.get('codec_name')}")
    if int(stream.get("sample_rate", 0)) != 44100:
        raise AudioValidationError(f"sample rate is not 44100: {stream.get('sample_rate')}")
    if int(stream.get("channels", 0)) != 1:
        raise AudioValidationError(f"channels is not mono: {stream.get('channels')}")
    bit_rate_raw = stream.get("bit_rate") or fmt.get("bit_rate") or "0"
    bit_rate = int(float(bit_rate_raw))
    if abs(bit_rate - 64000) > 8000:
        raise AudioValidationError(f"bitrate is not ~64 kbps: {bit_rate}")
    duration_raw = fmt.get("duration") or stream.get("duration") or "0"
    duration = float(duration_raw)
    if not math.isfinite(duration) or duration < MIN_CLIP_SECONDS or duration > max_seconds:
        raise AudioValidationError(
            f"duration {duration:.3f}s outside {MIN_CLIP_SECONDS}-{max_seconds}s"
        )

    decode = _run([
        "ffmpeg", "-hide_banner", "-v", "error", "-xerror", "-i", str(path),
        "-f", "null", "-",
    ])
    if decode.returncode != 0 or decode.stderr.strip():
        raise AudioValidationError(f"decode failed: {decode.stderr.strip()[:200]}")

    loud = _loudnorm_measure(path)
    lufs = loud["i"]
    true_peak = loud["tp"]
    if abs(lufs - TARGET_LUFS) > 1.0:
        raise AudioValidationError(f"loudness {lufs:.2f} LUFS outside {TARGET_LUFS:g} +/- 1")
    if true_peak > -1.0:
        raise AudioValidationError(f"true peak {true_peak:.2f} dBFS above -1 dBFS")

    silences = _silence_metrics(path, duration)
    if silences["leading"] > MAX_LEADING_SILENCE:
        raise AudioValidationError(
            f"leading silence {silences['leading'] * 1000:.0f} ms over "
            f"{MAX_LEADING_SILENCE * 1000:.0f} ms"
        )
    if silences["trailing"] > MAX_TRAILING_SILENCE:
        raise AudioValidationError(
            f"trailing silence {silences['trailing'] * 1000:.0f} ms over "
            f"{MAX_TRAILING_SILENCE * 1000:.0f} ms"
        )

    return {
        "duration": duration,
        "lufs": lufs,
        "true_peak": true_peak,
        "bitrate": bit_rate,
        "sample_rate": 44100,
        "channels": 1,
        "leading_silence": silences["leading"],
        "trailing_silence": silences["trailing"],
        "max_internal_silence": silences["max_internal"],
        "bytes": path.stat().st_size,
    }


def _encode_with_linear_loudnorm(
    source_path: Path,
    out_path: Path,
    max_seconds: float,
    tp_target: float,
) -> dict:
    measured = _loudnorm_measure(source_path)
    if not math.isfinite(measured["i"]) or not math.isfinite(measured["tp"]):
        raise AudioValidationError("clip is silent or unreadable")
    af = (
        f"loudnorm=I={TARGET_LUFS:g}:TP={tp_target:g}:LRA={TARGET_LRA}:"
        f"measured_I={measured['i']:.4f}:measured_TP={measured['tp']:.4f}:"
        f"measured_LRA={measured['lra']:.4f}:measured_thresh={measured['threshold']:.4f}:"
        f"offset={measured['offset']:.4f}:linear=true"
    )
    out_path.parent.mkdir(parents=True, exist_ok=True)
    part_path = out_path.with_name(out_path.name + ".part")
    try:
        proc = _run([
            "ffmpeg", "-y", "-hide_banner", "-nostdin", "-loglevel", "error",
            "-i", str(source_path), "-af", af,
            "-ar", "44100", "-ac", "1", "-c:a", "libmp3lame", "-b:a", "64k",
            "-map_metadata", "-1", "-f", "mp3", str(part_path),
        ])
        if proc.returncode != 0:
            raise AudioValidationError(f"ffmpeg encode failed: {proc.stderr.strip()[:200]}")
        metrics = validate_clip(part_path, max_seconds)
        os.replace(part_path, out_path)
        return metrics
    except Exception:
        try:
            part_path.unlink()
        except FileNotFoundError:
            pass
        raise


def _condition_peaks(
    raw_path: Path,
    conditioned_path: Path,
    raw_measure: dict,
    extra_gain_db: float,
    ceiling_db: float,
) -> None:
    """Gentle look-ahead peak limiting before linear loudnorm.

    Short, high-crest ElevenLabs lines cannot reach -16 LUFS under linear
    loudnorm without clipping the true-peak ceiling, so a transparent limiter
    trims the few peaks first; the final normalization/encoding is still
    two-pass linear loudnorm at I=-16, TP=-1.5..-2.5, LRA=7.
    """
    gain_db = (TARGET_LUFS - raw_measure["i"]) + extra_gain_db
    ceiling_linear = 10 ** (ceiling_db / 20.0)
    af = (
        f"volume={gain_db:.3f}dB,"
        f"alimiter=limit={ceiling_linear:.5f}:attack=5:release=80:level=disabled"
    )
    proc = _run([
        "ffmpeg", "-y", "-hide_banner", "-nostdin", "-loglevel", "error",
        "-i", str(raw_path), "-af", af,
        "-ar", "44100", "-ac", "1", "-c:a", "pcm_s16le", str(conditioned_path),
    ])
    if proc.returncode != 0:
        raise AudioValidationError(f"pre-conditioning failed: {proc.stderr.strip()[:200]}")


def postprocess_clip(raw_path: Path, out_path: Path, max_seconds: float) -> dict:
    raw_measure = _loudnorm_measure(raw_path)
    if not math.isfinite(raw_measure["i"]) or not math.isfinite(raw_measure["tp"]):
        raise AudioValidationError("raw clip is silent or unreadable")
    conditioned_path = raw_path.with_name(raw_path.stem + "-conditioned.wav")
    # First try the pure two-pass linear loudnorm. High-crest short lines that
    # linear loudnorm cannot lift to -16 without breaching the peak ceiling fall
    # through to a peak-conditioned two-pass linear pass.
    strategies = [
        ("linear", -1.5, 0.0, 0.0),
        ("linear", -2.0, 0.0, 0.0),
    ]
    # Extra drive into the limiter raises loudness for high-crest takes; try
    # increasing amounts until the final MP3 validates.
    for extra in (2.0, 4.0, 6.0, 8.0, 10.0, 12.0, 14.0):
        strategies.append(("conditioned", -1.5, extra, -2.0))
        strategies.append(("conditioned", -2.0, extra, -2.5))
    last_error: Exception | None = None
    for mode, tp_target, extra_gain_db, ceiling_db in strategies:
        try:
            if mode == "linear":
                source = raw_path
            else:
                _condition_peaks(
                    raw_path, conditioned_path, raw_measure, extra_gain_db, ceiling_db
                )
                source = conditioned_path
            metrics = _encode_with_linear_loudnorm(
                source, out_path, max_seconds, tp_target
            )
            metrics["strategy"] = f"{mode}:tp={tp_target:g}"
            return metrics
        except AudioValidationError as exc:
            last_error = exc
            continue
    raise last_error or AudioValidationError("clip validation failed")


# ---------------------------------------------------------------------------
# ElevenLabs request (env key only, redacted errors, bounded retries)


def redact(message: str, api_key: str) -> str:
    if not message:
        return message
    cleaned = message.replace(api_key, "[redacted]")
    # Redact any token-like run (long identifiers/keys) defensively.
    cleaned = re.sub(r"\b[A-Za-z0-9_-]{40,}\b", "[redacted]", cleaned)
    cleaned = re.sub(r"(xi-api-key|Authorization)\s*[:=]\s*\S+", r"\1: [redacted]", cleaned, flags=re.I)
    return cleaned


def require_api_key() -> str:
    key = os.environ.get("ELEVENLABS_API_KEY", "").strip()
    if not key:
        raise FatalVoiceError(
            "ELEVENLABS_API_KEY environment variable is required for generation "
            "(the key is never read from a file or argument)"
        )
    return key


def _is_retryable_status(status: int) -> bool:
    return status == 429 or 500 <= status <= 599


def fetch_raw_audio(text: str, voice_id: str, api_key: str) -> bytes:
    url = (
        f"https://api.elevenlabs.io/v1/text-to-speech/{voice_id}"
        f"?output_format={REQUEST_OUTPUT_FORMAT}"
    )
    payload = json.dumps({
        "text": text,
        "model_id": VOICE_MODEL,
        "voice_settings": VOICE_SETTINGS,
    }).encode("utf-8")
    headers = {
        "xi-api-key": api_key,
        "Content-Type": "application/json",
        "Accept": "audio/mpeg",
    }
    max_attempts = 4
    last_error = "unknown"
    for attempt in range(1, max_attempts + 1):
        request = urllib.request.Request(url, data=payload, headers=headers, method="POST")
        try:
            with urllib.request.urlopen(request, timeout=90) as response:
                status = getattr(response, "status", 200)
                body = response.read()
                content_type = (response.headers.get("Content-Type") or "").lower()
                if status != 200:
                    raise VoiceError(f"unexpected HTTP {status}")
                if "audio/mpeg" not in content_type:
                    raise FatalVoiceError(
                        f"unexpected response content-type: {content_type or 'missing'}"
                    )
                if not body:
                    raise VoiceError("empty audio response")
                return body
        except urllib.error.HTTPError as exc:
            status = exc.code
            try:
                raw_error = exc.read(1024).decode("utf-8", errors="replace")
            except Exception:
                raw_error = ""
            snippet = redact(re.sub(r"\s+", " ", raw_error).strip(), api_key)[:240]
            detail = f"HTTP {status}" + (f": {snippet}" if snippet else "")
            if not _is_retryable_status(status):
                # 401/403/422 and other client errors fail fast without retrying.
                raise FatalVoiceError(detail) from None
            last_error = detail
            if attempt == max_attempts:
                break
            retry_after = exc.headers.get("Retry-After") if exc.headers else None
            delay: float
            if retry_after:
                try:
                    delay = min(30.0, max(0.0, float(retry_after)))
                except ValueError:
                    delay = float(2 ** (attempt - 1)) + random.uniform(0.0, 0.3)
            else:
                delay = float(2 ** (attempt - 1)) + random.uniform(0.0, 0.3)
            time.sleep(delay)
        except (urllib.error.URLError, socket.timeout, TimeoutError, ConnectionError, OSError) as exc:
            reason = redact(str(getattr(exc, "reason", exc)), api_key)
            last_error = f"network error: {reason[:160]}"
            if attempt == max_attempts:
                break
            time.sleep(float(2 ** (attempt - 1)) + random.uniform(0.0, 0.3))
    raise VoiceError(f"request failed after {max_attempts} attempts: {last_error}")


def generate_clip(text: str, voice_id: str, api_key: str, out_path: Path) -> dict:
    raw = fetch_raw_audio(text, voice_id, api_key)
    max_seconds = entry_max_seconds(text)
    with tempfile.TemporaryDirectory(prefix="chessie-voice-") as temp_dir:
        raw_path = Path(temp_dir) / "raw.mp3"
        raw_path.write_bytes(raw)
        return postprocess_clip(raw_path, out_path, max_seconds)


# ---------------------------------------------------------------------------
# Commands


def cmd_dry_run(entries: list[dict]) -> int:
    missing = [
        entry for entry in entries
        if not (VOICE_DIR / clip_filename(entry["sha256"])).is_file()
        or (VOICE_DIR / clip_filename(entry["sha256"])).stat().st_size <= 0
    ]
    existing = len(entries) - len(missing)
    missing_chars = sum(len(entry["text"]) for entry in missing)
    estimated_bytes = 0
    for entry in missing:
        chars = len(entry["text"])
        seconds = max(0.6, chars / 15.0 + 0.25)
        estimated_bytes += int(seconds * 8000)
    total_chars = sum(len(entry["text"]) for entry in entries)
    print("mode=dry-run (offline, no key needed)")
    print(f"inventory={len(entries)} text_chars={total_chars}")
    print(f"existing={existing} missing={len(missing)}")
    print(f"missing_chars={missing_chars}")
    print(f"estimated_bytes={estimated_bytes} estimated_mb={estimated_bytes / (1024 * 1024):.2f}")
    print("use --generate with ELEVENLABS_API_KEY in the environment to create missing clips")
    return 0


def cmd_verify(entries: list[dict]) -> int:
    errors: list[str] = []
    if not VOICE_DIR.is_dir():
        errors.append(f"voice directory missing: {VOICE_DIR}")
        files: list[Path] = []
    else:
        files = sorted(
            path for path in VOICE_DIR.iterdir()
            if path.is_file() and not path.name.startswith(".")
        )
    expected_names = {clip_filename(entry["sha256"]) for entry in entries}
    missing: list[str] = []
    empty: list[str] = []
    total_bytes = 0
    present = 0
    for name in sorted(expected_names):
        path = VOICE_DIR / name
        if not path.is_file():
            missing.append(name)
            continue
        size = path.stat().st_size
        if size <= 0:
            empty.append(name)
            continue
        present += 1
        total_bytes += size
    orphan_files = sorted(path.name for path in files if path.name not in expected_names)
    if missing:
        errors.append(f"{len(missing)} missing clip(s)")
    if empty:
        errors.append(f"{len(empty)} empty clip(s)")
    if orphan_files:
        errors.append(f"{len(orphan_files)} orphan file(s)")
    if total_bytes > HARD_CAP_BYTES:
        errors.append(
            f"voice assets {total_bytes} bytes exceed hard cap {HARD_CAP_BYTES} bytes (8 MB)"
        )
    target_met = total_bytes <= TARGET_BYTES
    print("mode=verify (offline)")
    print(f"inventory={len(entries)}")
    print(f"present={present} missing={len(missing)} empty={len(empty)} orphans={len(orphan_files)}")
    print(
        f"total_bytes={total_bytes} total_mb={total_bytes / (1024 * 1024):.3f} "
        f"target_6mb={'ok' if target_met else 'over'} hard_cap_8mb="
        f"{'ok' if total_bytes <= HARD_CAP_BYTES else 'over'}"
    )
    if missing:
        print("missing_hashes=" + ",".join(name[:64] for name in missing[:8]))
    if orphan_files:
        print("orphan_files=" + ",".join(orphan_files[:8]))
    if errors:
        for error in errors:
            print(f"FAIL: {error}")
        return 1
    print("PASS: inventory and assets match exactly within budget")
    return 0


def _generate_audition(entries_metrics: list[dict], voice_name: str, slug: str, text: str,
                       api_key: str, out_path: Path, force: bool) -> tuple[dict | None, str | None]:
    if out_path.is_file() and out_path.stat().st_size > 0 and not force:
        try:
            metrics = validate_clip(out_path, MAX_CLIP_SECONDS)
            return metrics, None
        except AudioValidationError as exc:
            return None, str(exc)
    voice_id = dict(AUDITION_VOICES)[voice_name]
    try:
        metrics = generate_clip(text, voice_id, api_key, out_path)
        return metrics, None
    except Exception as exc:  # noqa: BLE001 - report redacted per clip
        return None, redact(str(exc), api_key)


def cmd_audition(force: bool) -> int:
    api_key = require_api_key()
    entries = load_inventory()
    AUDITION_DIR.mkdir(parents=True, exist_ok=True)
    rows: list[dict] = []
    failures: list[str] = []
    for voice_name, _voice_id in AUDITION_VOICES:
        for slug, text in AUDITION_HERO_LINES:
            filename = f"{voice_name}-{slug}.mp3"
            out_path = AUDITION_DIR / filename
            metrics, error = _generate_audition([], voice_name, slug, text, api_key, out_path, force)
            if metrics is None:
                failures.append(f"{filename}: {error}")
                print(f"audition FAIL {filename}: {error}")
                continue
            print(
                f"audition ok {filename} duration={metrics['duration']:.2f}s "
                f"lufs={metrics['lufs']:.2f} peak={metrics['true_peak']:.2f}"
            )
            rows.append({
                "voice": voice_name,
                "slug": slug,
                "file": filename,
                "text": text,
                "duration_s": f"{metrics['duration']:.3f}",
                "lufs": f"{metrics['lufs']:.2f}",
                "true_peak_db": f"{metrics['true_peak']:.2f}",
                "bitrate_bps": metrics["bitrate"],
                "sample_rate": metrics["sample_rate"],
                "channels": metrics["channels"],
                "leading_ms": f"{metrics['leading_silence'] * 1000:.0f}",
                "trailing_ms": f"{metrics['trailing_silence'] * 1000:.0f}",
                "asr_transcript": "",
                "asr_verdict": "",
            })

    columns = [
        "voice", "slug", "file", "text", "duration_s", "lufs", "true_peak_db",
        "bitrate_bps", "sample_rate", "channels", "leading_ms", "trailing_ms",
        "asr_transcript", "asr_verdict",
    ]
    report_path = AUDITION_DIR / "audition-report.tsv"
    with report_path.open("w", encoding="utf-8") as handle:
        handle.write("\t".join(columns) + "\n")
        for row in rows:
            handle.write("\t".join(str(row[column]) for column in columns) + "\n")

    config_path = AUDITION_DIR / "voice-config.json"
    config = {
        "chosen_voice_name": VOICE_NAME,
        "chosen_voice_id": VOICE_ID,
        "model_id": VOICE_MODEL,
        "voice_settings": VOICE_SETTINGS,
        "request_output_format": REQUEST_OUTPUT_FORMAT,
        "delivery": {
            "codec": "mp3",
            "bitrate": "64k",
            "sample_rate": 44100,
            "channels": 1,
            "loudness": (
                "two-pass ffmpeg loudnorm I=-16:TP=-1.5:LRA=7 (linear); "
                "transparent look-ahead peak conditioning for high-crest short lines; "
                "TP lowered to -2.0/-2.5 only when MP3 true-peak overshoot requires headroom"
            ),
        },
        "audition_voices": {name: voice_id for name, voice_id in AUDITION_VOICES},
        "audition_hero_lines": {slug: text for slug, text in AUDITION_HERO_LINES},
        "inventory_count": len(entries),
        "key_handling": "ELEVENLABS_API_KEY environment variable only; key never stored or logged",
    }
    config_path.write_text(json.dumps(config, indent=2) + "\n", encoding="utf-8")

    if failures:
        print(f"audition failures={len(failures)}")
        return 1
    print(f"audition complete: clips={len(rows)} report={report_path}")
    return 0


def cmd_generate(entries: list[dict], workers: int, force: bool) -> int:
    api_key = require_api_key()
    VOICE_DIR.mkdir(parents=True, exist_ok=True)
    tasks = []
    skipped = 0
    for entry in entries:
        out_path = VOICE_DIR / clip_filename(entry["sha256"])
        if not force and out_path.is_file() and out_path.stat().st_size > 0:
            skipped += 1
            continue
        tasks.append((entry, out_path))
    print(f"generate: inventory={len(entries)} existing_skip={skipped} todo={len(tasks)}")
    if not tasks:
        print("generate: nothing to do")
        return 0
    workers = max(1, min(workers, 8))
    generated = 0
    failures: list[str] = []
    fatal: str | None = None
    start = time.time()
    with concurrent.futures.ThreadPoolExecutor(max_workers=workers) as executor:
        future_map = {
            executor.submit(generate_clip, entry["text"], VOICE_ID, api_key, out_path): (entry, out_path)
            for entry, out_path in tasks
        }
        for future in concurrent.futures.as_completed(future_map):
            entry, out_path = future_map[future]
            try:
                metrics = future.result()
                generated += 1
                print(
                    f"ok {entry['sha256'][:12]} {metrics['duration']:.2f}s "
                    f"{metrics['lufs']:.1f}LUFS peak={metrics['true_peak']:.1f} "
                    f"bytes={metrics['bytes']}"
                )
            except FatalVoiceError as exc:
                fatal = redact(str(exc), api_key)
                for pending in future_map:
                    pending.cancel()
                break
            except Exception as exc:  # noqa: BLE001 - per clip failure, redacted
                message = redact(str(exc), api_key)
                failures.append(f"{entry['sha256'][:12]}: {message}")
                print(f"FAIL {entry['sha256'][:12]}: {message}")
    elapsed = time.time() - start
    total_bytes = sum(
        (VOICE_DIR / clip_filename(entry["sha256"])).stat().st_size
        for entry in entries
        if (VOICE_DIR / clip_filename(entry["sha256"])).is_file()
    )
    print(
        f"generate summary: generated={generated} skipped={skipped} "
        f"failed={len(failures)} seconds={elapsed:.1f}"
    )
    print(
        f"voice assets now: total_bytes={total_bytes} "
        f"total_mb={total_bytes / (1024 * 1024):.3f} files_present="
        f"{sum(1 for entry in entries if (VOICE_DIR / clip_filename(entry['sha256'])).is_file())}"
        f"/{len(entries)}"
    )
    if fatal is not None:
        print(f"FAIL (fatal): {fatal}")
        return 2
    if failures:
        print("generate finished with failures; rerun to resume remaining clips")
        return 1
    return 0


def main(argv: list[str]) -> int:
    parser = argparse.ArgumentParser(description="Generate/verify Chessie offline voice clips")
    parser.add_argument("--verify", action="store_true", help="offline inventory <-> asset verification")
    parser.add_argument("--generate", action="store_true", help="generate missing clips via ElevenLabs")
    parser.add_argument("--audition", action="store_true", help="generate 3 voices x 3 hero audition clips")
    parser.add_argument("--write-inventory", action="store_true", help="rebuild tools/voice_inventory.json from sources")
    parser.add_argument("--workers", type=int, default=2, help="parallel generation workers (default 2)")
    parser.add_argument("--force", action="store_true", help="regenerate existing clips/auditions")
    args = parser.parse_args(argv)

    modes = [
        name for name, selected in [
            ("--verify", args.verify),
            ("--generate", args.generate),
            ("--audition", args.audition),
            ("--write-inventory", args.write_inventory),
        ] if selected
    ]
    if len(modes) > 1:
        print(f"Choose one mode, got: {', '.join(modes)}", file=sys.stderr)
        return 2

    try:
        if args.write_inventory:
            inventory = write_inventory()
            chars = sum(len(entry["text"]) for entry in inventory)
            print(f"wrote {INVENTORY_PATH}: entries={len(inventory)} chars={chars}")
            return 0
        entries = load_inventory()
        if args.verify:
            return cmd_verify(entries)
        if args.audition:
            return cmd_audition(args.force)
        if args.generate:
            return cmd_generate(entries, args.workers, args.force)
        return cmd_dry_run(entries)
    except FatalVoiceError as exc:
        print(f"error: {exc}", file=sys.stderr)
        return 2
    except VoiceError as exc:
        print(f"error: {exc}", file=sys.stderr)
        return 1
    except subprocess.TimeoutExpired as exc:
        print(f"error: external command timed out: {exc}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
