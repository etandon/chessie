#!/usr/bin/env python3
"""Import validated CC0 Mate-in-1 puzzles from the Lichess Open Puzzle Database.

Source: https://database.lichess.org/lichess_db_puzzle.csv.zst (CC0 Public Domain)

Streams the compressed CSV via curl + zstdcat, stops once enough high-quality
candidate Mate-in-1 puzzles are collected, normalizes every position to White
to move, verifies every position and mating move set with python-chess, and
merges the selected puzzles into Chessie's bundled puzzles.json after the
existing handcrafted Mate-in-1 puzzles.

Usage:
  .context/tmp/venv/bin/python chessie/tools/import_lichess_mates.py --count 1000
"""

from __future__ import annotations

import argparse
import csv
import io
import json
import subprocess
import sys
from pathlib import Path

import chess

ROOT = Path(__file__).resolve().parent.parent
PUZZLES_PATH = ROOT / "app" / "src" / "main" / "assets" / "puzzles" / "puzzles.json"
LICHESS_URL = "https://database.lichess.org/lichess_db_puzzle.csv.zst"

MATE1_HINT = "Look for a move that gives check and leaves the black king no escape."

PIECE_LABELS = {
    chess.QUEEN: "Queen",
    chess.ROOK: "Rook",
    chess.BISHOP: "Bishop",
    chess.KNIGHT: "Knight",
    chess.PAWN: "Pawn",
    chess.KING: "King",
}


def canonical_white_fen(board: chess.Board) -> str:
    """Return a clean White-to-move FEN with no castling/ep rights."""
    clean = board.copy(stack=False)
    clean.turn = chess.WHITE
    clean.castling_rights = chess.BB_EMPTY
    clean.ep_square = None
    clean.halfmove_clock = 0
    clean.fullmove_number = 1
    return clean.fen()


def explanation_for_piece(piece_type: chess.PieceType) -> str:
    if piece_type == chess.QUEEN:
        return "The queen traps the king. Checkmate!"
    if piece_type == chess.ROOK:
        return "The rook traps the king. Checkmate!"
    return "Checkmate! The king is in check and has no escape. You win!"


def instruction_for_piece(piece_type: chess.PieceType) -> str:
    label = PIECE_LABELS.get(piece_type)
    if label in ("Queen", "Rook", "Bishop", "Knight", "Pawn"):
        return f"White to move. Find {label} checkmate!"
    return "White to move. Find checkmate!"


def difficulty_for_rating(rating: int) -> int:
    if rating < 900:
        return 1
    if rating < 1250:
        return 2
    return 3


def parse_candidate(row: list[str], seen_fens: set[str]) -> dict | None:
    if len(row) < 8:
        return None
    puzzle_id, fen, moves_str, rating_s, _rd, pop_s, plays_s, themes_s = row[:8]
    themes = themes_s.split()
    if "mateIn1" not in themes:
        return None
    try:
        rating = int(rating_s)
        popularity = int(pop_s)
        nb_plays = int(plays_s)
    except ValueError:
        return None
    if popularity < 80 or nb_plays < 100:
        return None

    moves = moves_str.split()
    if len(moves) != 2:
        return None

    try:
        board = chess.Board(fen)
        setup_move = chess.Move.from_uci(moves[0])
        if setup_move not in board.legal_moves:
            return None
        board.push(setup_move)
        answer_move = chess.Move.from_uci(moves[1])
        if answer_move not in board.legal_moves:
            return None
    except ValueError:
        return None

    # Normalize to White to move by mirroring colors & ranks if Black to move.
    if board.turn == chess.BLACK:
        board = board.mirror()

    # Strip castling & en passant, then re-verify legality and mating move set.
    clean_fen = canonical_white_fen(board)
    if clean_fen in seen_fens:
        return None

    clean_board = chess.Board(clean_fen)
    if not clean_board.is_valid() or clean_board.is_check() or clean_board.is_game_over():
        return None

    mating_moves: list[chess.Move] = []
    for move in clean_board.legal_moves:
        clean_board.push(move)
        is_mate = clean_board.is_checkmate()
        clean_board.pop()
        if is_mate:
            mating_moves.append(move)

    if not mating_moves:
        return None

    # Avoid promotion mates so tap-tap UI never needs a promotion dialog.
    if any(m.promotion is not None for m in mating_moves):
        return None

    primary = mating_moves[0]
    mover = clean_board.piece_at(primary.from_square)
    if mover is None or mover.color != chess.WHITE:
        return None

    piece_count = len(clean_board.piece_map())
    seen_fens.add(clean_fen)
    return {
        "puzzle": {
            "id": f"mate-lichess-{puzzle_id}",
            "kind": "mate1",
            "fen": clean_fen,
            "solutions": sorted(m.uci() for m in mating_moves),
            "instruction": instruction_for_piece(mover.piece_type),
            "hint": MATE1_HINT,
            "difficulty": difficulty_for_rating(rating),
            "explanation": explanation_for_piece(mover.piece_type),
        },
        "rating": rating,
        "piece_count": piece_count,
        "piece_type": mover.piece_type,
        "popularity": popularity,
    }


def stream_lichess_candidates(
    existing_fens: set[str],
    pool_size: int,
) -> list[dict]:
    seen_fens = set(existing_fens)
    candidates: list[dict] = []

    curl = subprocess.Popen(
        ["curl", "-sL", LICHESS_URL],
        stdout=subprocess.PIPE,
        stderr=subprocess.DEVNULL,
    )
    zstd = subprocess.Popen(
        ["zstdcat"],
        stdin=curl.stdout,
        stdout=subprocess.PIPE,
        stderr=subprocess.DEVNULL,
    )
    assert curl.stdout is not None and zstd.stdout is not None
    curl.stdout.close()

    try:
        reader = csv.reader(io.TextIOWrapper(zstd.stdout, encoding="utf-8", errors="replace"))
        for row in reader:
            item = parse_candidate(row, seen_fens)
            if item is not None:
                candidates.append(item)
                if len(candidates) >= pool_size:
                    break
    finally:
        zstd.terminate()
        curl.terminate()
        zstd.wait()
        curl.wait()

    return candidates


def select_diverse_mates(candidates: list[dict], count: int) -> list[dict]:
    # Sort easiest and cleanest first (rating ascending, fewer pieces, higher popularity).
    candidates.sort(key=lambda c: (c["rating"], c["piece_count"], -c["popularity"], c["puzzle"]["id"]))

    if len(candidates) < count:
        raise SystemExit(f"Only collected {len(candidates)} candidates, need {count}")

    selected = candidates[:count]
    return selected


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--count", type=int, default=1000, help="Number of Lichess mate-in-1 puzzles to add")
    parser.add_argument("--pool", type=int, default=3500, help="Candidate pool size to stream before selecting")
    parser.add_argument("--dry-run", action="store_true", help="Do not write puzzles.json")
    args = parser.parse_args()

    data = json.loads(PUZZLES_PATH.read_text(encoding="utf-8"))
    mate_pack = next((p for p in data["packs"] if p["id"] == "mate1"), None)
    if mate_pack is None:
        raise SystemExit("mate1 pack not found in puzzles.json")

    # Preserve all handcrafted non-Lichess mate1 puzzles first.
    handcrafted = [p for p in mate_pack["puzzles"] if not p["id"].startswith("mate-lichess-")]
    existing_fens = {p["fen"] for pack in data["packs"] for p in pack["puzzles"]}

    print(f"Handcrafted mate1 puzzles: {len(handcrafted)}", flush=True)
    print(f"Streaming Lichess CC0 puzzle DB for pool={args.pool} candidates...", flush=True)
    candidates = stream_lichess_candidates(existing_fens, pool_size=args.pool)
    print(f"Collected {len(candidates)} validated unique mate-in-1 candidates.", flush=True)

    selected = select_diverse_mates(candidates, args.count)
    piece_counts: dict[str, int] = {}
    ratings = [c["rating"] for c in selected]
    for c in selected:
        name = PIECE_LABELS[c["piece_type"]]
        piece_counts[name] = piece_counts.get(name, 0) + 1

    print(
        f"Selected {len(selected)} puzzles | rating {min(ratings)}..{max(ratings)} "
        f"| pieces={piece_counts}",
        flush=True,
    )

    if args.dry_run:
        return

    mate_pack["puzzles"] = handcrafted + [c["puzzle"] for c in selected]
    PUZZLES_PATH.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")
    total = sum(len(p["puzzles"]) for p in data["packs"])
    print(
        f"Wrote {PUZZLES_PATH}: mate1={len(mate_pack['puzzles'])}, total={total}",
        flush=True,
    )


if __name__ == "__main__":
    main()
