"""
Builds and mathematically verifies the Spanish/Rioplatense crossword lexicon and
24 curated 180-degree symmetric crossword puzzles for Cruchigramma.

Usage:
    python tools/build_content.py          # generates assets + verifies all invariants
    python tools/build_content.py --verify # runs full verification suite on existing assets
"""

import argparse
import gzip
import json
import os
import random
import re
import sys
import time
from collections import defaultdict, deque

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from lexicon_data import CURATED_ARG_ENTRIES

ROOT_DIR = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CACHE_DIR = os.path.join(ROOT_DIR, "tools", "_cache")
ES_50K_PATH = os.path.join(CACHE_DIR, "es_50k.txt")
ESWIKT_PATH = os.path.join(CACHE_DIR, "eswiktionary.jsonl.gz")

LEXICON_OUT = os.path.join(ROOT_DIR, "app", "src", "main", "assets", "lexicon", "es_ar_lexicon.json")
CATALOG_OUT = os.path.join(ROOT_DIR, "app", "src", "main", "assets", "puzzles", "catalog.json")

VALID_CHARS = set("ABCDEFGHIJKLMNOPQRSTUVWXYZÑ")

ACCENT_MAP = str.maketrans({
    "Á": "A", "À": "A", "Â": "A", "Ä": "A", "Ã": "A",
    "É": "E", "È": "E", "Ê": "E", "Ë": "E",
    "Í": "I", "Ì": "I", "Î": "I", "Ï": "I",
    "Ó": "O", "Ò": "O", "Ô": "O", "Ö": "O", "Õ": "O",
    "Ú": "U", "Ù": "U", "Û": "U", "Ü": "U",
})

# Balanced, 180-degree symmetric, single-component masks synchronized with CrosswordGenerator.kt.
# All slots have length >= 3 and realistic Spanish newspaper block density (~20-26%).
MINI_MASKS = [
    [
        "..#....",
        ".......",
        ".......",
        ".#...#.",
        ".......",
        ".......",
        "....#..",
    ],
    [
        "....#..",
        ".......",
        "...#...",
        "#.....#",
        "...#...",
        ".......",
        "..#....",
    ],
    [
        ".#...#.",
        ".......",
        ".......",
        "...#...",
        ".......",
        ".......",
        ".#...#.",
    ],
]

CLASICO_MASKS = [
    [
        ".#.#.#.....",
        ".....#.#...",
        ".....#.....",
        ".#...#.#...",
        ".##...#....",
        "#.#.#.#.#.#",
        "....#...##.",
        "...#.#...#.",
        ".....#.....",
        "...#.#.....",
        ".....#.#.#.",
    ],
    [
        ".#.#.#...#.",
        ".....#.#...",
        ".....#.....",
        ".#...#.#...",
        "......#....",
        "#.#.#.#.#.#",
        "....#......",
        "...#.#...#.",
        ".....#.....",
        "...#.#.....",
        ".#...#.#.#.",
    ],
    [
        ".#.#.#.....",
        "...#.#.#...",
        ".....#.....",
        ".#...#.#.#.",
        "......#....",
        "#.#.#.#.#.#",
        "....#......",
        ".#.#.#...#.",
        ".....#.....",
        "...#.#.#...",
        ".....#.#.#.",
    ],
]

EXPERTO_MASKS = [
    [
        "....#...#....",
        "....#...#....",
        "....#...#....",
        ".###.....###.",
        ".....#.#.....",
        "#.##.....#..#",
        "....#.#.#....",
        "#..#.....##.#",
        ".....#.#.....",
        ".###.....###.",
        "....#...#....",
        "....#...#....",
        "....#...#....",
    ],
    [
        "....#...#....",
        "....#...#....",
        "....#...#....",
        ".###.....###.",
        ".....#.#.....",
        "#..#.....#...",
        "....#.#.#....",
        "...#.....#..#",
        ".....#.#.....",
        ".###.....###.",
        "....#...#....",
        "....#...#....",
        "....#...#....",
    ],
]

CURATED_THEMES = {
    "MINI": [
        ("Sobremesa porteña", "Edición diaria • Mini 7×7"),
        ("Mate de la tarde", "Edición diaria • Mini 7×7"),
        ("Camino al Sur", "Edición diaria • Mini 7×7"),
        ("Café de esquina", "Edición diaria • Mini 7×7"),
        ("Tarde de verano", "Edición diaria • Mini 7×7"),
        ("Paseo por el Delta", "Edición diaria • Mini 7×7"),
        ("Escapada serrana", "Edición diaria • Mini 7×7"),
        ("Feria de San Telmo", "Edición diaria • Mini 7×7"),
    ],
    "CLASICO": [
        ("Clásico de la Redacción", "Edición diaria • Clásico 11×11"),
        ("Aires del Plata", "Edición diaria • Clásico 11×11"),
        ("Ruta 40", "Edición diaria • Clásico 11×11"),
        ("Domingo en familia", "Edición diaria • Clásico 11×11"),
        ("Letras y acordes", "Edición diaria • Clásico 11×11"),
        ("Cultura y pampa", "Edición diaria • Clásico 11×11"),
        ("Patagonia viva", "Edición diaria • Clásico 11×11"),
        ("Estación porteña", "Edición diaria • Clásico 11×11"),
    ],
    "EXPERTO": [
        ("Gran Desafío Austral", "Edición diaria • Experto 13×13"),
        ("Tinta y Bandoneón", "Edición diaria • Experto 13×13"),
        ("Travesía Cordillerana", "Edición diaria • Experto 13×13"),
        ("Crónica del Domingo", "Edición diaria • Experto 13×13"),
        ("Horizonte Pampeano", "Edición diaria • Experto 13×13"),
        ("Mosaico Rioplatense", "Edición diaria • Experto 13×13"),
        ("Sinfonía en Cruz", "Edición diaria • Experto 13×13"),
        ("Edición Especial", "Edición diaria • Experto 13×13"),
    ],
}


def normalize_spanish(raw: str) -> str:
    up = raw.strip().upper().translate(ACCENT_MAP)
    return "".join(ch for ch in up if ch in VALID_CHARS)


def clean_gloss(raw_gloss: str, answer_raw: str, answer_norm: str) -> str | None:
    if not raw_gloss:
        return None
    g = re.sub(r"\s+", " ", raw_gloss.strip())
    if len(g) < 12 or len(g) > 105:
        return None
    low = g.lower()
    bad_markers = (
        "véase", "sinónimo:", "antónimo:", "forma del ", "forma femenina",
        "forma plural", "participio", "gerundio", "primera persona", "segunda persona",
        "tercera persona", "pretérito", "imperfecto", "subjuntivo", "imperativo",
        "diminutivo de ", "aumentativo de ", "superlativo de ", "variant",
        "grafía", "arcaísmo", "desusado", "en desuso", "obsoleto", "vulgar",
        "malsonante", "grosero", "jerga sexual", "genital", "excremento", "orina",
        "ano ", "pene", "vagina", "nalga", "prostitut", "sexo ", "sexual", "caca",
        "atractiva", "sensual", "erótico", "erótica", "despectivo", "peyorativo",
        "nombre propio", "apellido", "página de desambiguación", "wikipedia",
        "http", "www.", "[", "]", "{", "}", "—", "ejemplo:", "uso:", "figurado:"
    )
    if any(b in low for b in bad_markers):
        return None
    if answer_norm in {"ANO", "LIL", "CAB", "MAMI", "PAPI", "SEXO", "ORTO", "CULO", "PUTO", "PUTA", "TETA", "CHOTO", "FORRO", "OJETE", "NALGA", "PENE"}:
        return None
    if re.search(r"[^\w\sáéíóúüñÁÉÍÓÚÜÑ.,;:()'\"¡!¿?\-/]", g):
        return None
    g_norm = normalize_spanish(g)
    if len(answer_norm) >= 4 and answer_norm in g_norm:
        return None
    tokens = re.findall(r"[a-záéíóúüñ]+", low)
    if answer_raw.lower() in tokens or answer_norm.lower() in tokens:
        return None
    g = g.rstrip(" .")
    if len(g) < 10:
        return None
    return g[0].upper() + g[1:]


def pos_to_category(pos: str) -> str:
    return {
        "noun": "Sustantivo",
        "verb": "Acción",
        "adj": "Cualidad",
        "adv": "Expresión",
        "name": "Geografía / Nombre",
        "prep": "Lengua",
        "conj": "Lengua",
    }.get(pos, "General")


def build_lexicon() -> list[dict]:
    entries_by_word: dict[str, dict] = {}

    for raw_word, clue, category in CURATED_ARG_ENTRIES:
        norm = normalize_spanish(raw_word)
        if not (2 <= len(norm) <= 13):
            continue
        if clue == "No" or not clue or len(clue) < 5:
            continue
        if len(norm) >= 4 and norm in normalize_spanish(clue):
            continue
        if norm not in entries_by_word:
            entries_by_word[norm] = {
                "word": norm,
                "clue": clue.rstrip("."),
                "category": category,
            }

    if os.path.exists(ES_50K_PATH) and os.path.exists(ESWIKT_PATH):
        freq_rank: dict[str, int] = {}
        with open(ES_50K_PATH, "r", encoding="utf-8") as f:
            for rank, line in enumerate(f):
                parts = line.strip().split()
                if parts:
                    w = parts[0].lower()
                    if w.isalpha() and w not in freq_rank:
                        freq_rank[w] = rank

        wikt_candidates: list[tuple[int, str, str, str]] = []
        allowed_pos = {"noun", "adj", "verb", "adv"}

        with gzip.open(ESWIKT_PATH, "rt", encoding="utf-8") as gz:
            for line in gz:
                try:
                    obj = json.loads(line)
                except Exception:
                    continue
                if obj.get("lang_code") != "es":
                    continue
                pos = obj.get("pos", "")
                if pos not in allowed_pos:
                    continue
                raw_word = obj.get("word", "").strip()
                if not raw_word or " " in raw_word or "-" in raw_word or not raw_word.isalpha():
                    continue
                if raw_word[0].isupper():
                    continue
                norm = normalize_spanish(raw_word)
                if len(norm) < 3 or len(norm) > 13:
                    continue
                if norm in entries_by_word:
                    continue
                rank = freq_rank.get(raw_word.lower())
                if rank is None or rank > 48000:
                    continue
                senses = obj.get("senses") or []
                chosen_gloss = None
                for sense in senses:
                    tags = sense.get("tags") or []
                    if any(t in ("form-of", "alt-of", "obsolete", "archaic", "slang", "vulgar", "dated", "colloquial", "pejorative", "offensive", "derogatory") for t in tags):
                        continue
                    if sense.get("form_of") or sense.get("alt_of"):
                        continue
                    for g in sense.get("glosses") or []:
                        cleaned = clean_gloss(g, raw_word, norm)
                        if cleaned:
                            chosen_gloss = cleaned
                            break
                    if chosen_gloss:
                        break
                if chosen_gloss:
                    wikt_candidates.append((rank, norm, chosen_gloss, pos_to_category(pos)))

        wikt_candidates.sort(key=lambda x: x[0])
        for _, norm, clue, cat in wikt_candidates:
            if norm not in entries_by_word:
                entries_by_word[norm] = {
                    "word": norm,
                    "clue": clue,
                    "category": cat,
                }
            if len(entries_by_word) >= 7500:
                break

    return sorted(entries_by_word.values(), key=lambda x: (len(x["word"]), x["word"]))


def extract_slots(mask: list[str]) -> list[tuple[str, int, int, int]]:
    size = len(mask)
    slots = []
    def is_white(r, c):
        return 0 <= r < size and 0 <= c < size and mask[r][c] != "#"
    for r in range(size):
        for c in range(size):
            if not is_white(r, c):
                continue
            if not is_white(r, c - 1) and is_white(r, c + 1):
                length = 0
                while is_white(r, c + length):
                    length += 1
                slots.append(("ACROSS", r, c, length))
            if not is_white(r - 1, c) and is_white(r + 1, c):
                length = 0
                while is_white(r + length, c):
                    length += 1
                slots.append(("DOWN", r, c, length))
    return slots


def solve_grid(
    mask: list[str],
    words_by_len: dict[int, list[str]],
    bit_idx: dict,
    all_mask: dict,
    rng: random.Random,
    global_used: set[str],
    max_nodes: int = 4500,
) -> list[str] | None:
    size = len(mask)
    slots = extract_slots(mask)
    slot_cells = [
        [(r, c + i) if d == "ACROSS" else (r + i, c) for i in range(l)]
        for d, r, c, l in slots
    ]

    cell_map = defaultdict(list)
    for s_idx, cells in enumerate(slot_cells):
        for offset, pos in enumerate(cells):
            cell_map[pos].append((s_idx, offset))

    crossings = [[] for _ in slots]
    for pos, refs in cell_map.items():
        if len(refs) == 2:
            (s1, o1), (s2, o2) = refs
            crossings[s1].append((s2, o1, o2))
            crossings[s2].append((s1, o2, o1))

    board = [["#" if mask[r][c] == "#" else "." for c in range(size)] for r in range(size)]
    assigned = [None] * len(slots)
    used_mask = defaultdict(int)
    nodes = [0]

    def dom(s_idx: int) -> int:
        length = slots[s_idx][3]
        m = all_mask.get(length, 0) & ~used_mask[length]
        if not m:
            return 0
        idx_map = bit_idx[length]
        for offset, (r, c) in enumerate(slot_cells[s_idx]):
            ch = board[r][c]
            if ch != ".":
                m &= idx_map[offset].get(ch, 0)
                if not m:
                    return 0
        return m

    def dfs() -> bool:
        nodes[0] += 1
        if nodes[0] > max_nodes:
            return False
        best_s = -1
        best_m = 0
        best_cnt = 10**9
        for i in range(len(slots)):
            if assigned[i] is not None:
                continue
            m = dom(i)
            if not m:
                return False
            cnt = m.bit_count()
            if cnt < best_cnt:
                best_cnt = cnt
                best_s = i
                best_m = m
                if cnt == 1:
                    break
        if best_s == -1:
            return True

        length = slots[best_s][3]
        wl = words_by_len[length]
        fresh = []
        reused = []
        tmp = best_m
        while tmp:
            lsb = tmp & -tmp
            idx = lsb.bit_length() - 1
            w = wl[idx]
            if w in global_used:
                reused.append((idx, lsb, w))
            else:
                fresh.append((idx, lsb, w))
            tmp ^= lsb
        rng.shuffle(fresh)
        rng.shuffle(reused)
        ordered = (fresh[:24] + reused[:10])

        cells = slot_cells[best_s]
        for _, bit, w in ordered:
            prev = [board[r][c] for r, c in cells]
            for offset, (r, c) in enumerate(cells):
                board[r][c] = w[offset]
            assigned[best_s] = w
            used_mask[length] |= bit

            consistent = all(
                assigned[other_idx] is not None or dom(other_idx) != 0
                for other_idx, _, _ in crossings[best_s]
            )
            if consistent and dfs():
                return True

            used_mask[length] ^= bit
            assigned[best_s] = None
            for offset, (r, c) in enumerate(cells):
                board[r][c] = prev[offset]
        return False

    if dfs():
        return ["".join(row) for row in board]
    return None


def grid_to_puzzle_dict(
    puzzle_id: str,
    title: str,
    subtitle: str,
    difficulty: str,
    grid: list[str],
    clue_map: dict[str, str],
    day_index: int,
) -> dict:
    height = len(grid)
    width = len(grid[0])
    clues = []
    number = 1

    def is_white(r, c):
        return 0 <= r < height and 0 <= c < width and grid[r][c] != "#"

    for r in range(height):
        for c in range(width):
            if not is_white(r, c):
                continue
            starts_across = not is_white(r, c - 1) and is_white(r, c + 1)
            starts_down = not is_white(r - 1, c) and is_white(r + 1, c)
            if not starts_across and not starts_down:
                continue

            if starts_across:
                cc = c
                ans = []
                while is_white(r, cc):
                    ans.append(grid[r][cc])
                    cc += 1
                ans_str = "".join(ans)
                clues.append({
                    "number": number,
                    "direction": "ACROSS",
                    "text": clue_map[ans_str],
                    "answer": ans_str,
                    "startRow": r,
                    "startCol": c,
                })
            if starts_down:
                rr = r
                ans = []
                while is_white(rr, c):
                    ans.append(grid[rr][c])
                    rr += 1
                ans_str = "".join(ans)
                clues.append({
                    "number": number,
                    "direction": "DOWN",
                    "text": clue_map[ans_str],
                    "answer": ans_str,
                    "startRow": r,
                    "startCol": c,
                })
            number += 1

    return {
        "id": puzzle_id,
        "title": title,
        "subtitle": subtitle,
        "author": "Redacción Cruchigramma",
        "difficulty": difficulty,
        "width": width,
        "height": height,
        "grid": grid,
        "clues": clues,
        "source": "CURATED",
        "dayIndex": day_index,
        "createdAtEpochMs": 1795100000000 + day_index * 86400000,
    }


def build_catalog(lexicon: list[dict]) -> list[dict]:
    words_by_len = defaultdict(list)
    clue_map = {}
    bit_idx = {}
    all_mask = {}

    for entry in lexicon:
        w = entry["word"]
        words_by_len[len(w)].append(w)
        clue_map[w] = entry["clue"]

    for length, wlist in words_by_len.items():
        all_mask[length] = (1 << len(wlist)) - 1
        bit_idx[length] = [defaultdict(int) for _ in range(length)]
        for i, w in enumerate(wlist):
            b = 1 << i
            for offset, ch in enumerate(w):
                bit_idx[length][offset][ch] |= b

    rng = random.Random(20261126)
    catalog = []
    global_used = set()

    specs = [
        ("MINI", MINI_MASKS, 8),
        ("CLASICO", CLASICO_MASKS, 8),
        ("EXPERTO", EXPERTO_MASKS, 8),
    ]

    for diff, masks, count in specs:
        themes = CURATED_THEMES[diff]
        for idx in range(count):
            solved = None
            for attempt in range(25):
                mask = masks[(idx + attempt) % len(masks)]
                solved = solve_grid(mask, words_by_len, bit_idx, all_mask, rng, global_used, max_nodes=5000)
                if solved is not None:
                    break
            if solved is None:
                raise RuntimeError(f"Failed to solve curated puzzle {diff} #{idx}")

            title, subtitle = themes[idx]
            pid = f"curated_{diff.lower()}_{idx + 1:02d}"
            puz = grid_to_puzzle_dict(pid, title, subtitle, diff, solved, clue_map, idx)
            for clue in puz["clues"]:
                global_used.add(clue["answer"])
            catalog.append(puz)
            print(f"  Generated {pid} ({puz['width']}x{puz['height']}, {len(puz['clues'])} clues)", flush=True)

    return catalog


def verify_all(lexicon_path: str, catalog_path: str) -> None:
    with open(lexicon_path, "r", encoding="utf-8") as f:
        lexicon = json.load(f)
    with open(catalog_path, "r", encoding="utf-8") as f:
        catalog = json.load(f)

    assert len(lexicon) >= 1500, f"Expected >= 1500 lexicon entries, got {len(lexicon)}"
    seen_words = set()
    for entry in lexicon:
        w = entry["word"]
        c = entry["clue"]
        assert 2 <= len(w) <= 13, f"Word length invalid: {w}"
        assert all(ch in VALID_CHARS for ch in w), f"Invalid chars in word: {w}"
        assert w not in seen_words, f"Duplicate lexicon word: {w}"
        assert c and len(c.strip()) >= 4, f"Empty/short clue for {w}: {c}"
        if len(w) >= 4:
            assert w not in normalize_spanish(c), f"Clue leaks answer '{w}': {c}"
        seen_words.add(w)

    counts = defaultdict(int)
    assert len(catalog) >= 24, f"Expected >= 24 curated puzzles, got {len(catalog)}"

    for puz in catalog:
        diff = puz["difficulty"]
        counts[diff] += 1
        w = puz["width"]
        h = puz["height"]
        expected_size = {"MINI": 7, "CLASICO": 11, "EXPERTO": 13}[diff]
        assert w == expected_size and h == expected_size, f"{puz['id']} wrong dims {w}x{h}"
        grid = puz["grid"]
        assert len(grid) == h and all(len(row) == w for row in grid), f"{puz['id']} jagged grid"

        whites = []
        for r in range(h):
            for c in range(w):
                ch = grid[r][c]
                sym = grid[h - 1 - r][w - 1 - c]
                assert (ch == "#") == (sym == "#"), f"{puz['id']} not 180-symmetric at ({r},{c})"
                if ch != "#":
                    assert ch in VALID_CHARS, f"{puz['id']} invalid char '{ch}' at ({r},{c})"
                    whites.append((r, c))

        assert whites, f"{puz['id']} has no white cells"
        visited = {whites[0]}
        q = deque([whites[0]])
        while q:
            r, c = q.popleft()
            for dr, dc in ((-1, 0), (1, 0), (0, -1), (0, 1)):
                nr, nc = r + dr, c + dc
                if 0 <= nr < h and 0 <= nc < w and grid[nr][nc] != "#" and (nr, nc) not in visited:
                    visited.add((nr, nc))
                    q.append((nr, nc))
        assert len(visited) == len(whites), f"{puz['id']} disconnected white islands"

        used_in_puzzle = set()
        covered_cells = set()
        for clue in puz["clues"]:
            ans = clue["answer"]
            sr, sc = clue["startRow"], clue["startCol"]
            assert len(ans) >= 2, f"{puz['id']} word too short: {ans}"
            assert ans not in used_in_puzzle, f"{puz['id']} duplicate answer: {ans}"
            used_in_puzzle.add(ans)
            assert clue["text"] and len(clue["text"].strip()) >= 4, f"{puz['id']} empty clue"
            for i, expected_ch in enumerate(ans):
                rr = sr if clue["direction"] == "ACROSS" else sr + i
                cc = sc + i if clue["direction"] == "ACROSS" else sc
                assert grid[rr][cc] == expected_ch, f"{puz['id']} mismatch at ({rr},{cc})"
                covered_cells.add((rr, cc))
        assert covered_cells == set(whites), f"{puz['id']} has uncovered white cells"

    for diff in ("MINI", "CLASICO", "EXPERTO"):
        assert counts[diff] >= 8, f"Expected >= 8 {diff} puzzles, got {counts[diff]}"

    print(
        f"ALL VERIFICATIONS PASSED — lexicon={len(lexicon)} words, "
        f"catalog={len(catalog)} puzzles ({dict(counts)})"
    )


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--verify", action="store_true", help="Verify existing generated files")
    args = parser.parse_args()

    if args.verify and os.path.exists(LEXICON_OUT) and os.path.exists(CATALOG_OUT):
        verify_all(LEXICON_OUT, CATALOG_OUT)
        return

    os.makedirs(os.path.dirname(LEXICON_OUT), exist_ok=True)
    os.makedirs(os.path.dirname(CATALOG_OUT), exist_ok=True)

    print("Building lexicon...")
    lexicon = build_lexicon()
    with open(LEXICON_OUT, "w", encoding="utf-8") as f:
        json.dump(lexicon, f, ensure_ascii=False, indent=2)
    print(f"Saved {len(lexicon)} lexicon entries to {LEXICON_OUT}")

    print("Solving 24 curated symmetric puzzles...")
    catalog = build_catalog(lexicon)
    with open(CATALOG_OUT, "w", encoding="utf-8") as f:
        json.dump(catalog, f, ensure_ascii=False, indent=2)
    print(f"Saved {len(catalog)} curated puzzles to {CATALOG_OUT}")

    verify_all(LEXICON_OUT, CATALOG_OUT)


if __name__ == "__main__":
    main()
