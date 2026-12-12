#!/usr/bin/env python3
"""Generate and validate Chessie's bundled puzzle packs with python-chess.

Every puzzle is checked against the reference rules implementation before it is
written to app/src/main/assets/puzzles/puzzles.json. The Kotlin engine re-checks
the same puzzles in unit tests, so a mistake has to survive two engines to ship.

Run:
  .context/tmp/venv/bin/python chessie/tools/generate_puzzles.py
"""
import json
import os
import random
import sys
from pathlib import Path

import chess

ROOT = Path(__file__).resolve().parent.parent
OUT = Path(os.environ.get(
    "CHESSIE_PUZZLE_OUT",
    ROOT / "app" / "src" / "main" / "assets" / "puzzles" / "puzzles.json",
))
random.seed(20261212)

PIECE_NAMES = {
    chess.PAWN: "pawn", chess.KNIGHT: "knight", chess.BISHOP: "bishop",
    chess.ROOK: "rook", chess.QUEEN: "queen", chess.KING: "king",
}
PIECE_EMOJI = {
    chess.PAWN: "🐣", chess.KNIGHT: "🐴", chess.BISHOP: "🎩",
    chess.ROOK: "🏰", chess.QUEEN: "👑", chess.KING: "🤴",
}
PACK_KEYS = {
    chess.PAWN: "pawns", chess.KNIGHT: "knights", chess.BISHOP: "bishops",
    chess.ROOK: "rooks", chess.QUEEN: "queens", chess.KING: "kings",
}
PACK_COLORS = {
    "pawns": "#FFD166", "knights": "#7BC8F6", "bishops": "#B39DDB",
    "rooks": "#90C7A0", "queens": "#F7A8C4", "kings": "#F2B880",
    "check": "#EF9A9A", "mate1": "#FFCE6B", "tactics": "#A5D6A7",
}


def square(name):
    return chess.parse_square(name)


def clean_fen(board):
    # Puzzles are always "White to move, no castling, no en passant".
    board.turn = chess.WHITE
    board.castling_rights = chess.BB_EMPTY
    board.ep_square = None
    board.halfmove_clock = 0
    board.fullmove_number = 1
    return board.fen()


def valid_for_kid(board):
    if not board.is_valid():
        return False
    if board.is_check():  # side to move must not already be in check
        return False
    return True


# ---------------------------------------------------------------------------
# Movement mazes: one white piece, kings parked in corners, reach the star.
# ---------------------------------------------------------------------------
def maze_candidates(piece_type, start, max_moves, min_moves, seen):
    start_sq = square(start) if isinstance(start, str) else start
    board = chess.Board(None)
    if piece_type != chess.KING:
        board.set_piece_at(square("a1"), chess.Piece(chess.KING, chess.WHITE))
    board.set_piece_at(square("h8"), chess.Piece(chess.KING, chess.BLACK))
    board.set_piece_at(start_sq, chess.Piece(piece_type, chess.WHITE))
    board.turn = chess.WHITE
    if not valid_for_kid(board):
        return None
    if board.is_attacked_by(chess.WHITE, square("h8")) and board.piece_at(square("h8")):
        return None

    # BFS over repeated white moves (practice mode keeps White to move).
    frontier = {start_sq: []}
    visited = {start_sq}
    layers = {0: {start_sq}}
    for depth in range(1, max_moves + 1):
        nxt = set()
        for sq in layers[depth - 1]:
            replay = board.copy()
            for uci in frontier[sq]:
                replay.push(chess.Move.from_uci(uci))
            replay.turn = chess.WHITE
            for move in replay.legal_moves:
                if move.from_square != sq:
                    continue
                to = move.to_square
                if to in visited:
                    continue
                visited.add(to)
                nxt.add(to)
                frontier[to] = frontier[sq] + [move.uci()]
        layers[depth] = nxt

    choices = []
    for sq in visited:
        if sq in (square("a1"), square("h8")):
            continue
        if chess.square_rank(sq) == 7 and piece_type == chess.PAWN:
            continue
        path = frontier[sq]
        if min_moves <= len(path) <= max_moves:
            # Prefer farther targets; they make a more interesting "maze".
            choices.append((len(path), sq, path))
    if not choices:
        return None
    choices.sort(key=lambda c: (-c[0], c[1]))
    for moves, target, path in choices:
        key = (piece_type, start_sq, target)
        if key in seen:
            continue
        seen.add(key)
        return {
            "id": f"maze-{PIECE_NAMES[piece_type]}-{chess.square_name(start_sq)}-{chess.square_name(target)}",
            "kind": "maze",
            "piece": PIECE_NAMES[piece_type],
            "fen": clean_fen(board),
            "start": chess.square_name(start_sq),
            "target": chess.square_name(target),
            "maxMoves": len(path),
            "instruction": f"Walk the {PIECE_NAMES[piece_type]} to the star!",
            "hint": MAZE_HINTS[piece_type],
            "difficulty": 1 if len(path) <= 1 else (2 if len(path) == 2 else 3),
        }
    return None


MAZE_HINTS = {
    chess.PAWN: "Pawns walk straight ahead one square. On their first step they can hop two!",
    chess.KNIGHT: "Knights jump in an L: two squares one way, then one square sideways.",
    chess.BISHOP: "Bishops slide diagonally, as far as the path is clear.",
    chess.ROOK: "Rooks slide in straight lines: across or up and down.",
    chess.QUEEN: "The queen slides straight or diagonally. She is super fast!",
    chess.KING: "The king takes one small step in any direction.",
}

MAZE_STARTS = {
    chess.PAWN: ["e2", "a2", "c2", "f2", "b2", "d2", "g2", "h2"],
    chess.KNIGHT: ["b1", "g1", "d4", "e5", "c3", "f3"],
    chess.BISHOP: ["c1", "f1", "d4", "e3", "c5", "f4", "a2"],
    chess.ROOK: ["a1", "h1", "d4", "b5", "e2", "c6", "c1", "a2"],
    chess.QUEEN: ["d1", "d3", "e4", "c4", "b2", "f5", "b1"],
    chess.KING: ["e1", "d4", "c3", "f4", "b2", "e5"],
}


def build_mazes():
    out = {}
    seen = set()
    limits = {
        chess.PAWN: (2, 4), chess.KNIGHT: (2, 4), chess.BISHOP: (2, 4),
        chess.ROOK: (2, 4), chess.QUEEN: (2, 4), chess.KING: (2, 4),
    }
    for piece_type, starts in MAZE_STARTS.items():
        puzzles = []
        for start in starts:
            lo, hi = limits[piece_type]
            p = maze_candidates(piece_type, start, hi, lo, seen)
            if p:
                puzzles.append(p)
            if len(puzzles) >= 6:
                break
        # Fill with easier ones if needed.
        if len(puzzles) < 4:
            for start in starts:
                p = maze_candidates(piece_type, start, 2, 1, seen)
                if p:
                    puzzles.append(p)
                if len(puzzles) >= 4:
                    break
        out[PACK_KEYS[piece_type]] = puzzles[:6]
    return out


# ---------------------------------------------------------------------------
# Capture puzzles: tap every enemy piece the white piece can take.
# ---------------------------------------------------------------------------
CAPTURE_SETUPS = {
    chess.PAWN: ["d4", "e4", "c4", "f4"],
    chess.KNIGHT: ["d4", "e4", "c4", "f4"],
    chess.BISHOP: ["d4", "e4", "c4", "f4"],
    chess.ROOK: ["d4", "e4", "c4", "f4"],
    chess.QUEEN: ["d3", "e4", "c4", "f4"],
    chess.KING: ["d4", "e4", "c4", "f4"],
}


def capture_targets(board, from_sq):
    targets = []
    for m in board.legal_moves:
        if m.from_square == from_sq and board.piece_at(m.to_square):
            p = board.piece_at(m.to_square)
            if p and p.piece_type != chess.KING:
                targets.append(chess.square_name(m.to_square))
    return targets


def build_captures():
    out = {}
    for piece_type, setups in CAPTURE_SETUPS.items():
        puzzles = []
        attempts = 0
        while len(puzzles) < 6 and attempts < 4000:
            attempts += 1
            start_name = random.choice(setups)
            from_sq = square(start_name)
            board = chess.Board(None)
            if piece_type != chess.KING:
                board.set_piece_at(square("a1"), chess.Piece(chess.KING, chess.WHITE))
            board.set_piece_at(square("h8"), chess.Piece(chess.KING, chess.BLACK))
            board.set_piece_at(from_sq, chess.Piece(piece_type, chess.WHITE))
            board.turn = chess.WHITE
            if not valid_for_kid(board):
                continue
            if board.is_attacked_by(chess.WHITE, square("h8")):
                continue
            # Find squares this piece could capture on in one move from here.
            probe = board.copy()
            candidate_targets = []
            for m in probe.legal_moves:
                if m.from_square == from_sq and not probe.piece_at(m.to_square):
                    # Move a temporary enemy piece there to see if it is capturable.
                    pass
            # Easier: place enemies on squares reachable in one move.
            reachable = []
            if piece_type == chess.PAWN:
                # Pawns capture diagonally forward, not straight ahead.
                rank = chess.square_rank(from_sq)
                for df in (-1, 1):
                    f = chess.square_file(from_sq) + df
                    if 0 <= f <= 7 and rank + 1 <= 7:
                        reachable.append(chess.square(f, rank + 1))
            else:
                for m in probe.legal_moves:
                    if m.from_square == from_sq:
                        reachable.append(m.to_square)
            random.shuffle(reachable)
            enemy_piece = random.choice([chess.PAWN, chess.KNIGHT, chess.BISHOP, chess.ROOK])
            placed = 0
            for to_sq in reachable:
                if to_sq in (square("a1"), square("h8")) or board.piece_at(to_sq):
                    continue
                if random.random() < 0.55 and placed < 3:
                    board.set_piece_at(to_sq, chess.Piece(enemy_piece, chess.BLACK))
                    placed += 1
            if placed < 2:
                continue
            # Add decoys on squares not reachable in one move.
            free = [s for s in chess.SQUARES if board.piece_at(s) is None]
            random.shuffle(free)
            decoys = 0
            for to_sq in free:
                if to_sq in reachable or to_sq in (square("a1"), square("h8")):
                    continue
                if decoys >= 2:
                    break
                board.set_piece_at(to_sq, chess.Piece(chess.PAWN, chess.BLACK))
                if not valid_for_kid(board):
                    board.remove_piece_at(to_sq)
                    continue
                decoys += 1
            board.turn = chess.WHITE
            board.clear_stack()
            targets = capture_targets(board, from_sq)
            if len(targets) < 2 or not valid_for_kid(board):
                continue
            fen = clean_fen(board)
            if any(p["fen"] == fen for p in puzzles):
                continue
            puzzles.append({
                "id": f"capture-{PIECE_NAMES[piece_type]}-{len(puzzles)+1}",
                "kind": "capture",
                "piece": PIECE_NAMES[piece_type],
                "fen": fen,
                "start": start_name,
                "targets": sorted(targets),
                "instruction": f"Tap every piece the {PIECE_NAMES[piece_type]} can take!",
                "hint": f"Tap the {PIECE_NAMES[piece_type]}, then look at the dots.",
                "difficulty": 1 if len(targets) == 2 else 2,
            })
        out[PACK_KEYS[piece_type]] = puzzles
    return out


# ---------------------------------------------------------------------------
# Check-escape puzzles: the white king is in check; find any legal save.
# ---------------------------------------------------------------------------
def build_checks():
    puzzles = []
    attempts = 0
    while len(puzzles) < 15 and attempts < 20000:
        attempts += 1
        board = chess.Board(None)
        # Black king far from the action.
        board.set_piece_at(square("h8"), chess.Piece(chess.KING, chess.BLACK))
        wk = random.choice([square(s) for s in ["e1", "e4", "d4", "c3", "f3", "b2", "g2"]])
        board.set_piece_at(wk, chess.Piece(chess.KING, chess.WHITE))
        free = [s for s in chess.SQUARES if board.piece_at(s) is None and s != square("h8")]
        checker_sq = random.choice(free)
        checker_type = random.choice([chess.ROOK, chess.QUEEN, chess.BISHOP])
        board.set_piece_at(checker_sq, chess.Piece(checker_type, chess.BLACK))
        board.turn = chess.WHITE
        if not board.is_valid():
            continue
        if not board.is_check():
            continue
        legal = list(board.legal_moves)
        if not legal or board.is_checkmate():
            continue
        # Prefer positions with a small number of safe moves (focused).
        if len(legal) > 6:
            continue
        fen = clean_fen(board)
        if any(p["fen"] == fen for p in puzzles):
            continue
        puzzles.append({
            "id": f"check-{len(puzzles)+1}",
            "kind": "check",
            "fen": fen,
            "solutions": [m.uci() for m in legal],
            "instruction": "Your king is in check! Find a safe move.",
            "hint": "Move the king away, block the checker, or take it!",
            "difficulty": 1 if len(legal) <= 2 else 2,
        })
    return puzzles


# ---------------------------------------------------------------------------
# Mate in one puzzles, generated and proven by python-chess.
# ---------------------------------------------------------------------------
def mates_in_one(board):
    if not board.is_valid() or board.is_check():
        return []
    found = []
    for move in list(board.legal_moves):
        board.push(move)
        if board.is_checkmate():
            found.append(move.uci())
        board.pop()
    return found


def random_placement_board(pieces, white_to_move=True):
    """pieces: list of (PieceType, Color) to place randomly. Kings included."""
    for _ in range(60):
        board = chess.Board(None)
        used = set()
        ok = True
        for ptype, color in pieces:
            free = [s for s in chess.SQUARES if s not in used]
            random.shuffle(free)
            placed = False
            for sq in free:
                board.set_piece_at(sq, chess.Piece(ptype, color))
                if board.is_valid():
                    used.add(sq)
                    placed = True
                    break
                board.remove_piece_at(sq)
            if not placed:
                ok = False
                break
        if ok:
            board.turn = chess.WHITE if white_to_move else chess.BLACK
            if board.is_valid():
                return board
    return None


def king_near_edge_board(white_pieces, black_extras, max_tries=400):
    for _ in range(max_tries):
        bk_rank = random.choice([7, 7, 7, 6])
        bk_file = random.randint(0, 7)
        bk = chess.square(bk_file, bk_rank)
        wk_candidates = [s for s in chess.SQUARES
                         if chess.square_distance(s, bk) <= 2 and s != bk
                         and chess.square_rank(s) >= max(0, bk_rank - 2)]
        if not wk_candidates:
            continue
        wk = random.choice(wk_candidates)
        board = chess.Board(None)
        board.set_piece_at(bk, chess.Piece(chess.KING, chess.BLACK))
        board.set_piece_at(wk, chess.Piece(chess.KING, chess.WHITE))
        ok = True
        for ptype in white_pieces:
            free = [s for s in chess.SQUARES if board.piece_at(s) is None]
            random.shuffle(free)
            for sq in free:
                board.set_piece_at(sq, chess.Piece(ptype, chess.WHITE))
                if board.is_valid():
                    break
                board.remove_piece_at(sq)
            else:
                ok = False
                break
        if not ok:
            continue
        for ptype in black_extras:
            free = [s for s in chess.SQUARES if board.piece_at(s) is None]
            random.shuffle(free)
            for sq in free:
                board.set_piece_at(sq, chess.Piece(ptype, chess.BLACK))
                if board.is_valid():
                    break
                board.remove_piece_at(sq)
            else:
                ok = False
                break
        if not ok:
            continue
        board.turn = chess.WHITE
        if valid_for_kid(board):
            return board
    return None


def make_mate_puzzles(piece, count, extras, label, difficulty):
    puzzles = []
    seen = set()
    tries = 0
    while len(puzzles) < count and tries < 30000:
        tries += 1
        board = king_near_edge_board([piece], extras)
        if board is None:
            continue
        solutions = mates_in_one(board)
        if not solutions:
            continue
        fen = clean_fen(board)
        if fen in seen:
            continue
        seen.add(fen)
        piece_count = len(board.piece_map())
        name = {
            chess.QUEEN: "Queen",
            chess.ROOK: "Rook",
            chess.KNIGHT: "Knight",
            chess.BISHOP: "Bishop",
        }[piece]
        puzzles.append({
            "id": f"mate-{label}-{len(puzzles)+1}",
            "kind": "mate1",
            "fen": fen,
            "solutions": solutions,
            "instruction": f"White to move. Find {name} checkmate!",
            "hint": "Look for a move that gives check and leaves the black king no escape.",
            "difficulty": difficulty,
            "explanation": f"The {name.lower()} traps the king. Checkmate!",
            "pieceCount": piece_count,
        })
    puzzles.sort(key=lambda p: (p["pieceCount"], p["difficulty"]))
    for p in puzzles:
        p.pop("pieceCount", None)
    return puzzles


def build_mates():
    queen = make_mate_puzzles(chess.QUEEN, 18, [], "queen", 1)
    rook = make_mate_puzzles(chess.ROOK, 12, [], "rook", 2)
    queen_pawns = make_mate_puzzles(chess.QUEEN, 10, [chess.PAWN, chess.PAWN], "queen-pawns", 2)
    rook_pawns = make_mate_puzzles(chess.ROOK, 10, [chess.PAWN, chess.PAWN], "rook-pawns", 3)
    return queen + rook + queen_pawns + rook_pawns


# ---------------------------------------------------------------------------
# Assemble packs
# ---------------------------------------------------------------------------
def pack(pid, title, emoji, description, puzzles):
    return {
        "id": pid,
        "title": title,
        "emoji": emoji,
        "color": PACK_COLORS[pid],
        "description": description,
        "puzzles": puzzles,
    }


def main():
    mazes = build_mazes()
    captures = build_captures()
    checks = build_checks()
    mates = build_mates()

    packs = []
    titles = {
        "pawns": ("Pawn Party", "🐣", "Little pawns take their first steps."),
        "knights": ("Jumping Knights", "🐴", "Horses love to hop in an L!"),
        "bishops": ("Magic Bishops", "🎩", "Bishops zoom along the diagonals."),
        "rooks": ("Castle Rooks", "🏰", "Rooks roll in straight lines."),
        "queens": ("Queen's Castle", "👑", "The queen can go almost anywhere!"),
        "kings": ("Brave Kings", "🤴", "Kings take one careful step."),
    }
    order = ["pawns", "knights", "bishops", "rooks", "queens", "kings"]
    for pid in order:
        puzzles = mazes.get(pid, []) + captures.get(pid, [])
        title, emoji, desc = titles[pid]
        packs.append(pack(pid, title, emoji, desc, puzzles))
    packs.append(pack("check", "King in Check", "🛡️", "Help the king find a safe spot!", checks))
    packs.append(pack("mate1", "Checkmate!", "🎉", "Win the game with one clever move.", mates))

    data = {
        "version": 1,
        "generatedBy": "python-chess 1.11.2",
        "packs": packs,
    }
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(json.dumps(data, indent=2), encoding="utf-8")

    total = sum(len(p["puzzles"]) for p in packs)
    print(f"Wrote {total} puzzles to {OUT}")
    for p in packs:
        kinds = {}
        for q in p["puzzles"]:
            kinds[q["kind"]] = kinds.get(q["kind"], 0) + 1
        print(f"  {p['id']:8} {len(p['puzzles']):3}  {kinds}")
    if total < 100:
        print("WARNING: fewer than 100 puzzles", file=sys.stderr)


def validate(path=OUT):
    data = json.loads(path.read_text(encoding="utf-8"))
    errors = []
    ids = set()
    total = 0
    for pk in data["packs"]:
        for p in pk["puzzles"]:
            total += 1
            if p["id"] in ids:
                errors.append(f"duplicate id {p['id']}")
            ids.add(p["id"])
            board = chess.Board(p["fen"])
            if board.turn != chess.WHITE:
                errors.append(f"{p['id']}: not white to move")
            if p["kind"] == "maze":
                start = square(p["start"])
                target = square(p["target"])
                if board.piece_at(start) is None:
                    errors.append(f"{p['id']}: no piece on start")
                    continue
                seen = {start}
                frontier = [start]
                path = {start: []}
                found = None
                for _ in range(p["maxMoves"]):
                    nxt = []
                    for sq in frontier:
                        b = board.copy()
                        for uci in path[sq]:
                            b.push(chess.Move.from_uci(uci))
                        b.turn = chess.WHITE
                        for m in b.legal_moves:
                            if m.from_square != sq or m.to_square in seen:
                                continue
                            seen.add(m.to_square)
                            path[m.to_square] = path[sq] + [m.uci()]
                            nxt.append(m.to_square)
                            if m.to_square == target:
                                found = path[m.to_square]
                    frontier = nxt
                    if found:
                        break
                if not found:
                    errors.append(f"{p['id']}: target not reachable in {p['maxMoves']}")
            elif p["kind"] == "capture":
                start = square(p["start"])
                legal_targets = set()
                for m in board.legal_moves:
                    if m.from_square == start and board.piece_at(m.to_square):
                        legal_targets.add(chess.square_name(m.to_square))
                if set(p["targets"]) != legal_targets:
                    errors.append(f"{p['id']}: targets {p['targets']} != legal {sorted(legal_targets)}")
            elif p["kind"] == "check":
                if not board.is_check():
                    errors.append(f"{p['id']}: king not in check")
                legal = {m.uci() for m in board.legal_moves}
                for uci in p["solutions"]:
                    if uci not in legal:
                        errors.append(f"{p['id']}: illegal save {uci}")
            elif p["kind"] == "mate1":
                legal = {m.uci() for m in board.legal_moves}
                for uci in p["solutions"]:
                    if uci not in legal:
                        errors.append(f"{p['id']}: illegal mate {uci}")
                        continue
                    b = board.copy()
                    b.push(chess.Move.from_uci(uci))
                    if not b.is_checkmate():
                        errors.append(f"{p['id']}: {uci} is not mate")
    print(f"Validated {total} puzzles, {len(errors)} errors")
    for e in errors[:30]:
        print("  ERROR:", e)
    return errors


if __name__ == "__main__":
    main()
    validate()
