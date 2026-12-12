#!/usr/bin/env python3
"""Tiny Android UI driver for Chessie's QA runs.

Uses the platform's own accessibility tree (uiautomator) and input injection, so
it drives the real installed app rather than a mock. Compose test tags are
exposed as resource-ids by ChessieApp (testTagsAsResourceId = true).

Examples:
  tools/ui.py dump
  tools/ui.py tap --id square-e2
  tools/ui.py tap --text "Pawn Party"
  tools/ui.py wait --id puzzle-card-maze-pawn-e2-e5 --timeout 5
  tools/ui.py screenshot sprints/sprint-01/evidence/home.png
"""
import argparse
import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

SDK = os.environ.get("ANDROID_HOME", "/opt/homebrew/share/android-commandlinetools")
ADB = os.environ.get("ADB", os.path.join(SDK, "platform-tools", "adb"))


def run(args, capture=True, binary=False):
    return subprocess.run(
        [ADB] + args,
        check=True,
        text=capture and not binary,
        capture_output=capture,
    )


def dump_xml():
    run(["shell", "uiautomator", "dump", "/sdcard/chessie-ui.xml"])
    out = run(["exec-out", "cat", "/sdcard/chessie-ui.xml"]).stdout
    return out


def nodes(xml):
    root = ET.fromstring(xml)
    for n in root.iter("node"):
        yield n


def bounds_center(node):
    m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.get("bounds", ""))
    if not m:
        return None
    x1, y1, x2, y2 = map(int, m.groups())
    return (x1 + x2) // 2, (y1 + y2) // 2


def find(xml, node_id=None, text=None, desc=None):
    for n in nodes(xml):
        if node_id and n.get("resource-id") == node_id:
            return n
        if text and text.lower() in (n.get("text") or "").lower():
            return n
        if desc and desc.lower() in (n.get("content-desc") or "").lower():
            return n
    return None


def wait_for(node_id=None, text=None, desc=None, timeout=10.0):
    deadline = time.time() + timeout
    while time.time() < deadline:
        try:
            xml = dump_xml()
            n = find(xml, node_id, text, desc)
            if n is not None:
                return xml, n
        except subprocess.CalledProcessError:
            pass
        time.sleep(0.4)
    raise SystemExit(f"timeout waiting for id={node_id} text={text} desc={desc}")


def main():
    p = argparse.ArgumentParser()
    sub = p.add_subparsers(dest="cmd", required=True)

    sub.add_parser("dump")

    t = sub.add_parser("tap")
    g = t.add_mutually_exclusive_group(required=True)
    g.add_argument("--id")
    g.add_argument("--text")
    g.add_argument("--desc")
    g.add_argument("--xy", help="absolute x,y")

    w = sub.add_parser("wait")
    g = w.add_mutually_exclusive_group(required=True)
    g.add_argument("--id")
    g.add_argument("--text")
    g.add_argument("--desc")
    w.add_argument("--timeout", type=float, default=10.0)

    s = sub.add_parser("screenshot")
    s.add_argument("path")

    sub.add_parser("screen-on")

    args = p.parse_args()

    if args.cmd == "dump":
        print(dump_xml())
    elif args.cmd == "screen-on":
        run(["shell", "input", "keyevent", "KEYCODE_WAKEUP"])
        run(["shell", "wm", "dismiss-keyguard"])
    elif args.cmd == "screenshot":
        os.makedirs(os.path.dirname(os.path.abspath(args.path)), exist_ok=True)
        with open(args.path, "wb") as f:
            f.write(run(["exec-out", "screencap", "-p"], binary=True).stdout)
        print(os.path.abspath(args.path))
    elif args.cmd == "wait":
        xml, n = wait_for(args.id, args.text, args.desc, args.timeout)
        c = bounds_center(n)
        print(f"found {n.get('resource-id') or n.get('text') or n.get('content-desc')} at {c}")
    elif args.cmd == "tap":
        if args.xy:
            x, y = map(int, args.xy.split(","))
        else:
            xml = dump_xml()
            n = find(xml, args.id, args.text, args.desc)
            if n is None:
                raise SystemExit(f"not found: id={args.id} text={args.text} desc={args.desc}")
            c = bounds_center(n)
            if c is None:
                raise SystemExit("node has no bounds")
            x, y = c
        run(["shell", "input", "tap", str(x), str(y)])
        print(f"tapped {x},{y}")


if __name__ == "__main__":
    main()
