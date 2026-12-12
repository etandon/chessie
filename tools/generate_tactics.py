#!/usr/bin/env python3
"""Append a validated 20-puzzle 'tactics' pack to the bundled JSON."""
import json, chess
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "app/src/main/assets/puzzles/puzzles.json"

HANGING = [
    ("q6k/8/8/8/8/8/8/R5K1 w - - 0 1", "a1a8", "Take the hanging queen!"),
    ("7k/8/7q/8/8/8/6K1/2B5 w - - 0 1", "c1h6", "The bishop sees a big piece."),
    ("7k/8/8/3q4/8/2N5/8/K7 w - - 0 1", "c3d5", "The knight can grab the queen."),
    ("7k/8/8/8/8/8/7K/R5r1 w - - 0 1", "a1g1", "Take the checker!"),
    ("6k1/8/8/3q4/8/8/8/3R2K1 w - - 0 1", "d1d5", "The rook can take the queen."),
    ("7k/8/8/8/8/8/2q5/1B5K w - - 0 1", "b1c2", "A little bishop, a big snack."),
]
FORKS = [
    ("6k1/3q4/8/8/4N3/8/8/7K w - - 0 1", "e4f6", "Jump to fork the king and queen."),
    ("4q1k1/8/8/8/4N3/8/8/7K w - - 0 1", "e4f6", "One jump, two targets."),
    ("3r4/8/8/6k1/8/8/8/3Q3K w - - 0 1", "d1d5", "Check the king and eye the rook."),
    ("4r1k1/8/8/8/4N3/8/8/7K w - - 0 1", "e4f6", "The knight can hit both."),
    ("4k3/8/8/5q2/2N5/8/8/7K w - - 0 1", "c4d6", "Fork the king and queen!"),
    ("6k1/8/8/3q4/4N3/8/8/K7 w - - 0 1", "e4f6", "A royal fork!"),
]
BACKRANK = [
    ("6k1/5ppp/8/8/8/8/5PPP/4R1K1 w - - 0 1", "e1e8", "The back rank is open!"),
    ("6k1/5ppp/8/8/8/8/5PPP/3Q2K1 w - - 0 1", "d1d8", "Send the queen to the back rank."),
    ("7k/5ppp/8/8/8/8/5PPP/4R1K1 w - - 0 1", "e1e8", "Trap the king on the edge."),
    ("2k5/1ppp4/8/8/8/8/5PPP/4R1K1 w - - 0 1", "e1e8", "The rook loves the eighth rank."),
    ("7k/5ppp/8/8/8/8/5PPP/3Q2K1 w - - 0 1", "d1d8", "One move, no escape."),
    ("6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1", "d1d8", "Finish on the back rank."),
    ("7k/5ppp/8/8/8/8/5PPP/3Q2K1 w - - 0 1", "d1d8", "Queen to the corner."),
    ("1k6/ppp2ppp/8/8/8/8/5PPP/4R1K1 w - - 0 1", "e1e8", "The last rank is empty."),
]

def make(kind, rows, start_index):
    out = []
    for i, (fen, uci, hint) in enumerate(rows):
        b = chess.Board(fen)
        assert b.is_valid(), fen
        move = chess.Move.from_uci(uci)
        assert move in b.legal_moves, (fen, uci)
        b.push(move)
        if kind == "backrank":
            assert b.is_checkmate(), (fen, uci, b.fen())
            instruction = "White to move. Find the back-rank mate!"
            explanation = "The rook or queen traps the king on the back rank. Checkmate!"
        elif kind == "fork":
            assert b.is_check() or b.is_checkmate(), (fen, uci)
            instruction = "Find the fork! One move attacks two pieces."
            explanation = "The forking piece attacks the king and another big piece."
        else:
            captured = b.piece_at(move.to_square)
            # The captured piece is gone after the move; inspect the parent.
            parent = chess.Board(fen)
            taken = parent.piece_at(move.to_square)
            assert taken is not None and taken.piece_type in (chess.QUEEN, chess.ROOK, chess.BISHOP, chess.KNIGHT)
            instruction = "Take the piece that is not defended!"
            explanation = "That piece was hanging. Free material!"
        out.append({
            "id": f"tactic-{kind}-{i+1}",
            "kind": "tactic",
            "fen": fen,
            "solutions": [uci],
            "instruction": instruction,
            "hint": hint,
            "difficulty": 1 if kind == "hanging" else (2 if kind == "fork" else 3),
            "explanation": explanation,
        })
    return out

def main():
    data = json.loads(OUT.read_text())
    puzzles = []
    puzzles += make("hanging", HANGING, 0)
    puzzles += make("fork", FORKS, 0)
    puzzles += make("backrank", BACKRANK, 0)
    pack = {
        "id": "tactics",
        "title": "Tricky Tricks",
        "emoji": "🧩",
        "color": "#A5D6A7",
        "description": "Hanging pieces, forks, and back-rank mates.",
        "puzzles": puzzles,
    }
    data["packs"] = [p for p in data["packs"] if p["id"] != "tactics"] + [pack]
    OUT.write_text(json.dumps(data, indent=2), encoding="utf-8")
    print(f"Added {len(puzzles)} tactics puzzles; total {sum(len(p['puzzles']) for p in data['packs'])}")

if __name__ == "__main__":
    main()
