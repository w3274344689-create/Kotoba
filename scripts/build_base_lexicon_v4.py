#!/usr/bin/env python3
"""
Kotoba v4 Automated Open-Source Base Lexicon ETL Pipeline
---------------------------------------------------------
Builds app/src/main/assets/databases/kotoba_content_v4.db (Room version = 4):
  1. Downloads & caches open-anki-jlpt-decks (Tanos N5-N1) and Kanjium accents.txt into data/raw/
  2. Preserves ALL 704 existing v3 cards (92 kana + 612 curated vocab) with exact stable_ids
     and marks them enrich_status = 'curated' (zero breakage to UserProgressDatabase FSRS IDs)
  3. Completes Stage 0 Kana to 104 items by adding the 12 voiced/semi-voiced youon
  4. Deduplicates Tanos entries in N5 -> N4 -> N3 -> N2 -> N1 order (lowest level wins)
  5. Enriches objective fields offline:
       - Kanjium pitch accent (NULL when unmatched)
       - fugashi (unidic-lite) + rule-based 7-POS classification
       - Automatic Romaji & verb/adjective conjugations
  6. Marks newly imported entries enrich_status = 'pending' ready for scripts/enrich_with_deepseek.py
"""

import csv
import re
import shutil
import sqlite3
import sys
from pathlib import Path
from typing import Dict, List, Optional, Tuple

import fugashi
import requests

ROOT = Path(__file__).resolve().parent.parent
RAW_DIR = ROOT / "data" / "raw"
TANOS_DIR = RAW_DIR / "open-anki-jlpt-decks"
KANJIUM_DIR = RAW_DIR / "kanjium"
DB_DIR = ROOT / "app" / "src" / "main" / "assets" / "databases"

V3_ASSET_DB = DB_DIR / "kotoba_content_v3.db"
V3_BACKUP_DB = RAW_DIR / "kotoba_content_v3_snapshot.db"
OUT_V4_DB = DB_DIR / "kotoba_content_v4.db"
SCHEMA_VERSION = 4

TANOS_URLS = {
    5: "https://raw.githubusercontent.com/jamsinclair/open-anki-jlpt-decks/main/src/n5.csv",
    4: "https://raw.githubusercontent.com/jamsinclair/open-anki-jlpt-decks/main/src/n4.csv",
    3: "https://raw.githubusercontent.com/jamsinclair/open-anki-jlpt-decks/main/src/n3.csv",
    2: "https://raw.githubusercontent.com/jamsinclair/open-anki-jlpt-decks/main/src/n2.csv",
    1: "https://raw.githubusercontent.com/jamsinclair/open-anki-jlpt-decks/main/src/n1.csv",
}
KANJIUM_URL = "https://raw.githubusercontent.com/mifunetoshiro/kanjium/master/data/source_files/raw/accents.txt"

POS_LABELS = {
    "V5": "五段动词",
    "V1": "一段动词",
    "VS": "サ变动词",
    "ADJ_I": "い形容词",
    "ADJ_NA": "な形容词",
    "NOUN": "名词",
    "ONO": "拟声拟态词",
}

# 12 missing voiced & semi-voiced youon to bring Stage 0 Kana from 92 -> 104
EXTRA_YOUON_12 = [
    ("kana_youon_093_gya", "ぎゃ", "ギャ", "gya", "YOUON", "ぎゃ行", 93,
     "ぎ + 小写ゃ，浊音拗音拼成一拍", "ぎゃく (逆) 相反",
     "0.24,0.30 0.72,0.24; 0.22,0.50 0.74,0.44; 0.44,0.16 0.58,0.62",
     "0.24,0.36 0.74,0.30; 0.20,0.58 0.78,0.52; 0.44,0.16 0.56,0.84"),
    ("kana_youon_094_gyu", "ぎゅ", "ギュ", "gyu", "YOUON", "ぎゃ行", 94,
     "ぎ + 小写ゅ，浊音拗音拼成一拍", "ぎゅうにく (牛肉) 牛肉",
     "0.24,0.30 0.72,0.24; 0.22,0.50 0.74,0.44; 0.44,0.16 0.58,0.62",
     "0.24,0.36 0.74,0.30; 0.20,0.58 0.78,0.52; 0.44,0.16 0.56,0.84"),
    ("kana_youon_095_gyo", "ぎょ", "ギョ", "gyo", "YOUON", "ぎゃ行", 95,
     "ぎ + 小写ょ，浊音拗音拼成一拍", "ぎょうざ (餃子) 饺子",
     "0.24,0.30 0.72,0.24; 0.22,0.50 0.74,0.44; 0.44,0.16 0.58,0.62",
     "0.24,0.36 0.74,0.30; 0.20,0.58 0.78,0.52; 0.44,0.16 0.56,0.84"),
    ("kana_youon_096_ja", "じゃ", "ジャ", "ja", "YOUON", "じゃ行", 96,
     "じ + 小写ゃ，高频浊音拗音", "じゃがいも 土豆",
     "0.34,0.18 0.34,0.68 0.46,0.82 0.72,0.68",
     "0.26,0.26 0.38,0.34; 0.20,0.46 0.34,0.54; 0.28,0.80 0.60,0.62 0.80,0.32"),
    ("kana_youon_097_ju", "じゅ", "ジュ", "ju", "YOUON", "じゃ行", 97,
     "じ + 小写ゅ，拼成一拍", "じゅぎょう (授業) 课程",
     "0.34,0.18 0.34,0.68 0.46,0.82 0.72,0.68",
     "0.26,0.26 0.38,0.34; 0.20,0.46 0.34,0.54; 0.28,0.80 0.60,0.62 0.80,0.32"),
    ("kana_youon_098_jo", "じょ", "ジョ", "jo", "YOUON", "じゃ行", 98,
     "じ + 小写ょ，拼成一拍", "じょうず (上手) 擅长",
     "0.34,0.18 0.34,0.68 0.46,0.82 0.72,0.68",
     "0.26,0.26 0.38,0.34; 0.20,0.46 0.34,0.54; 0.28,0.80 0.60,0.62 0.80,0.32"),
    ("kana_youon_099_bya", "びゃ", "ビャ", "bya", "YOUON", "びゃ行", 99,
     "び + 小写ゃ，浊音拗音（常用于连浊）", "さんびゃく (三百) 三百",
     "0.24,0.22 0.22,0.64 0.30,0.78; 0.46,0.36 0.78,0.34",
     "0.24,0.28 0.74,0.28; 0.24,0.28 0.24,0.76 0.74,0.76"),
    ("kana_youon_100_byu", "びゅ", "ビュ", "byu", "YOUON", "びゃ行", 100,
     "び + 小写ゅ，多见于外来语", "インタビュー 采访",
     "0.24,0.22 0.22,0.64 0.30,0.78; 0.46,0.36 0.78,0.34",
     "0.24,0.28 0.74,0.28; 0.24,0.28 0.24,0.76 0.74,0.76"),
    ("kana_youon_101_byo", "びょ", "ビョ", "byo", "YOUON", "びゃ行", 101,
     "び + 小写ょ，高频医疗词汇常用", "びょういん (病院) 医院",
     "0.24,0.22 0.22,0.64 0.30,0.78; 0.46,0.36 0.78,0.34",
     "0.24,0.28 0.74,0.28; 0.24,0.28 0.24,0.76 0.74,0.76"),
    ("kana_youon_102_pya", "ぴゃ", "ピャ", "pya", "YOUON", "ぴゃ行", 102,
     "ぴ + 小写ゃ，半浊音拗音（常用于数字音变）", "ろっぴゃく (六百) 六百",
     "0.24,0.22 0.22,0.64 0.30,0.78; 0.46,0.36 0.78,0.34",
     "0.24,0.28 0.74,0.28; 0.24,0.28 0.24,0.76 0.74,0.76"),
    ("kana_youon_103_pyu", "ぴゅ", "ピュ", "pyu", "YOUON", "ぴゃ行", 103,
     "ぴ + 小写ゅ，外来语高频", "コンピューター 电脑",
     "0.24,0.22 0.22,0.64 0.30,0.78; 0.46,0.36 0.78,0.34",
     "0.24,0.28 0.74,0.28; 0.24,0.28 0.24,0.76 0.74,0.76"),
    ("kana_youon_104_pyo", "ぴょ", "ピョ", "pyo", "YOUON", "ぴゃ行", 104,
     "ぴ + 小写ょ，半浊音拗音", "はっぴょう (発表) 发表",
     "0.24,0.22 0.22,0.64 0.30,0.78; 0.46,0.36 0.78,0.34",
     "0.24,0.28 0.74,0.28; 0.24,0.28 0.24,0.76 0.74,0.76"),
]

# ==================== Romaji & Conjugation Engine ====================
DIGRAPHS = {
    "きゃ": "kya", "きゅ": "kyu", "きょ": "kyo",
    "しゃ": "sha", "しゅ": "shu", "しょ": "sho",
    "ちゃ": "cha", "ちゅ": "chu", "ちょ": "cho",
    "にゃ": "nya", "にゅ": "nyu", "にょ": "nyo",
    "ひゃ": "hya", "ひゅ": "hyu", "ひょ": "hyo",
    "みゃ": "mya", "みゅ": "myu", "みょ": "myo",
    "りゃ": "rya", "りゅ": "ryu", "りょ": "ryo",
    "ぎゃ": "gya", "ぎゅ": "gyu", "ぎょ": "gyo",
    "じゃ": "ja",  "じゅ": "ju",  "じょ": "jo",
    "ぢゃ": "ja",  "ぢゅ": "ju",  "ぢょ": "jo",
    "びゃ": "bya", "びゅ": "byu", "びょ": "byo",
    "ぴゃ": "pya", "ぴゅ": "pyu", "ぴょ": "pyo",
    "ふぁ": "fa",  "ふぃ": "fi",  "ふぇ": "fe", "ふぉ": "fo",
    "てぃ": "ti",  "でぃ": "di",  "うぃ": "wi", "うぇ": "we", "うぉ": "wo",
    "ゔぁ": "va",  "ゔぃ": "vi",  "ゔぇ": "ve", "ゔぉ": "vo",
    "しぇ": "she", "じぇ": "je",  "ちぇ": "che", "つぁ": "tsa",
}

MONOGRAPHS = {
    "あ": "a", "い": "i", "う": "u", "え": "e", "お": "o",
    "か": "ka", "き": "ki", "く": "ku", "け": "ke", "こ": "ko",
    "さ": "sa", "し": "shi", "す": "su", "せ": "se", "そ": "so",
    "た": "ta", "ち": "chi", "つ": "tsu", "て": "te", "と": "to",
    "な": "na", "に": "ni", "ぬ": "nu", "ね": "ne", "の": "no",
    "は": "ha", "ひ": "hi", "ふ": "fu", "へ": "he", "ほ": "ho",
    "ま": "ma", "み": "mi", "む": "mu", "め": "me", "も": "mo",
    "や": "ya", "ゆ": "yu", "よ": "yo",
    "ら": "ra", "り": "ri", "る": "ru", "れ": "re", "ろ": "ro",
    "わ": "wa", "を": "wo", "ん": "n",
    "が": "ga", "ぎ": "gi", "ぐ": "gu", "げ": "ge", "ご": "go",
    "ざ": "za", "じ": "ji", "ず": "zu", "ぜ": "ze", "ぞ": "zo",
    "だ": "da", "ぢ": "ji", "づ": "zu", "で": "de", "ど": "do",
    "ば": "ba", "び": "bi", "ぶ": "bu", "べ": "be", "ぼ": "bo",
    "ぱ": "pa", "ぴ": "pi", "ぷ": "pu", "ぺ": "pe", "ぽ": "po",
    "ぁ": "a", "ぃ": "i", "ぅ": "u", "ぇ": "e", "ぉ": "o",
    "ゃ": "ya", "ゅ": "yu", "ょ": "yo", "ゔ": "vu",
}

GODAN_ROWS = {
    "う": ("い", "って", "わない", "った"),
    "つ": ("ち", "って", "たない", "った"),
    "る": ("り", "って", "らない", "った"),
    "む": ("み", "んで", "まない", "んだ"),
    "ぶ": ("び", "んで", "ばない", "んだ"),
    "ぬ": ("に", "んで", "なない", "んだ"),
    "く": ("き", "いて", "かない", "いた"),
    "ぐ": ("ぎ", "いで", "がない", "いだ"),
    "す": ("し", "して", "さない", "した"),
}


def katakana_to_hiragana(text: str) -> str:
    return "".join(chr(ord(c) - 0x60) if 0x30A1 <= ord(c) <= 0x30F6 else c for c in text)


def kana_to_romaji(kana: str) -> str:
    hira = katakana_to_hiragana(kana.strip())
    res: List[str] = []
    i = 0
    while i < len(hira):
        ch = hira[i]
        if ch == "っ" and i + 1 < len(hira):
            nxt = DIGRAPHS.get(hira[i + 1:i + 3]) or MONOGRAPHS.get(hira[i + 1], "")
            if nxt:
                res.append("t" if nxt.startswith("ch") else nxt[0])
            i += 1
            continue
        if ch == "ー" and res:
            last = res[-1]
            if last:
                res.append(last[-1])
            i += 1
            continue
        pair = hira[i:i + 2]
        if pair in DIGRAPHS:
            res.append(DIGRAPHS[pair])
            i += 2
            continue
        res.append(MONOGRAPHS.get(ch, ch))
        i += 1
    return "".join(res)


def generate_conjugations(kanji: str, reading: str, pos_code: str) -> str:
    base = kanji if kanji else reading
    if pos_code == "V5" and len(base) >= 2:
        stem, ending = base[:-1], base[-1]
        if base in ("行く", "いく"):
            return "ます形: 行きます|て形: 行って|ない形: 行かない|た形: 行った"
        if ending in GODAN_ROWS:
            i_end, te_end, nai_end, ta_end = GODAN_ROWS[ending]
            return f"ます形: {stem}{i_end}ます|て形: {stem}{te_end}|ない形: {stem}{nai_end}|た形: {stem}{ta_end}"
    elif pos_code == "V1" and base.endswith("る") and len(base) >= 2:
        stem = base[:-1]
        return f"ます形: {stem}ます|て形: {stem}て|ない形: {stem}ない|た形: {stem}た"
    elif pos_code == "VS":
        if base.endswith("する") and len(base) >= 3:
            stem = base[:-2]
            return f"ます形: {stem}します|て形: {stem}して|ない形: {stem}しない|名词形: {stem}"
        elif base in ("来る", "くる"):
            return "ます形: 来ます(きます)|て形: 来て(きて)|ない形: 来ない(こない)|た形: 来た(きた)"
        elif base in ("する", "為る"):
            return "ます形: します|て形: して|ない形: しない|た形: した"
        else:
            return f"ます形: {base}します|て形: {base}して|ない形: {base}しない"
    elif pos_code == "ADJ_I" and base.endswith("い") and len(base) >= 2:
        if base in ("いい", "良い", "よい"):
            return "否定: よくない|过去: よかった|副词: よく"
        stem = base[:-1]
        return f"否定: {stem}くない|过去: {stem}かった|副词: {stem}く"
    elif pos_code == "ADJ_NA":
        return f"修饰名词: {base}な〜|否定: {base}ではない|副词: {base}に"
    elif pos_code == "ONO":
        return f"搭配: {base}する / {base}と"
    return ""


# ==================== Download & Cache Open-Source Raw Files ====================
def download_if_missing(url: str, dest: Path) -> None:
    if dest.exists() and dest.stat().st_size > 0:
        return
    dest.parent.mkdir(parents=True, exist_ok=True)
    import time
    last_err = None
    for attempt in range(1, 6):
        try:
            print(f"Downloading {url} -> {dest} (attempt {attempt}/5)")
            resp = requests.get(
                url,
                timeout=30,
                headers={"Connection": "close", "User-Agent": "KotobaLexiconETL/4.0"},
            )
            resp.raise_for_status()
            dest.write_bytes(resp.content)
            return
        except Exception as e:
            last_err = e
            print(f"  Retryable download error ({attempt}/5): {e}")
            time.sleep(attempt * 1.5)
    raise RuntimeError(f"Failed to download {url} after 5 attempts: {last_err}")


def ensure_raw_sources() -> None:
    for lvl, url in TANOS_URLS.items():
        download_if_missing(url, TANOS_DIR / f"n{lvl}.csv")
    download_if_missing(KANJIUM_URL, KANJIUM_DIR / "accents.txt")


# ==================== Kanjium Pitch Accent Loader ====================
ACCENT_NUM_RE = re.compile(r"(?:\([^)]*\))?(\d+)")


def load_kanjium_accents(path: Path) -> Tuple[Dict[Tuple[str, str], int], Dict[str, int]]:
    exact_map: Dict[Tuple[str, str], int] = {}
    reading_map: Dict[str, int] = {}
    with path.open("r", encoding="utf-8", errors="ignore") as f:
        for line in f:
            parts = line.rstrip("\r\n").split("\t")
            if len(parts) < 3:
                continue
            surface = parts[0].strip()
            reading = katakana_to_hiragana(parts[1].strip())
            accent_raw = parts[2].strip()
            m = ACCENT_NUM_RE.search(accent_raw)
            if not m:
                continue
            accent = int(m.group(1))
            key = (surface, reading)
            if key not in exact_map:
                exact_map[key] = accent
            if reading and reading not in reading_map:
                reading_map[reading] = accent
    return exact_map, reading_map


def lookup_pitch(
    kanji: str,
    reading: str,
    exact_map: Dict[Tuple[str, str], int],
    reading_map: Dict[str, int],
) -> Optional[int]:
    hira = katakana_to_hiragana(reading)
    if kanji:
        hit = exact_map.get((kanji, hira))
        if hit is not None:
            return hit
        # Also try stripping trailing する for suru-verbs
        if kanji.endswith("する") and hira.endswith("する"):
            hit = exact_map.get((kanji[:-2], hira[:-2]))
            if hit is not None:
                return hit
    hit = exact_map.get((reading, hira))
    if hit is not None:
        return hit
    hit = reading_map.get(hira)
    if hit is not None:
        return hit
    if hira.endswith("する") and len(hira) > 2:
        return reading_map.get(hira[:-2])
    return None


# ==================== fugashi + Rule-Based 7-POS Classifier ====================
KANA_ONLY_RE = re.compile(r"^[\u3040-\u309F\u30A0-\u30FFー]+$")
REDUPLICATED_KANA_RE = re.compile(r"^([\u3040-\u309F\u30A0-\u30FF]{2})\1$")
RI_ONO_RE = re.compile(r"^[\u3040-\u309F\u30A0-\u30FF]{2,4}り$")


def classify_pos(tagger: fugashi.Tagger, kanji: str, reading: str, meaning_en: str) -> str:
    surface = kanji if kanji else reading
    hira = katakana_to_hiragana(reading)
    en_low = meaning_en.lower().strip()

    # Check explicit suru / kuru verbs first
    if surface in ("する", "為る", "来る", "くる") or (
        len(surface) >= 3 and surface.endswith("する") and hira.endswith("する")
    ):
        return "VS"

    # Pure kana reduplication (e.g. わくわく, どんどん, ばらばら) or ~っ~り onomatopoeia
    if KANA_ONLY_RE.match(surface):
        if REDUPLICATED_KANA_RE.match(hira):
            return "ONO"
        if ("っ" in hira or "ん" in hira) and RI_ONO_RE.match(hira) and not en_low.startswith("to "):
            return "ONO"

    # Run fugashi morphological analysis on surface (and fallback on reading)
    tokens = list(tagger(surface))
    if len(tokens) == 1:
        feat = tokens[0].feature
        pos1 = feat.pos1 or ""
        pos2 = feat.pos2 or ""
        ctype = feat.cType or ""

        if pos1 == "動詞":
            if "五段" in ctype:
                return "V5"
            if "一段" in ctype:
                return "V1"
            if "サ変" in ctype or "カ変" in ctype:
                return "VS"
            # Fallback by verb ending
            if hira.endswith("る"):
                return "V1"
            return "V5"
        if pos1 == "形容詞":
            return "ADJ_I"
        if pos1 == "形状詞":
            return "ADJ_NA"
        if pos1 in ("副詞", "感動詞", "接続詞"):
            return "ONO"
        if pos1 == "名詞":
            if "サ変" in pos2 and en_low.startswith("to "):
                return "VS"
            if "形状詞" in pos2:
                return "ADJ_NA"
            return "NOUN"

    # Multi-token compound analysis (check head/tail morpheme)
    if tokens:
        last = tokens[-1].feature
        first = tokens[0].feature
        l_pos1 = last.pos1 or ""
        l_ctype = last.cType or ""
        if l_pos1 == "動詞":
            if "五段" in l_ctype:
                return "V5"
            if "一段" in l_ctype:
                return "V1"
            if "サ変" in l_ctype or "カ変" in l_ctype:
                return "VS"
        if l_pos1 == "形容詞" and surface.endswith("い"):
            return "ADJ_I"
        if l_pos1 == "形状詞" or (first.pos1 == "形状詞" and len(tokens) == 2):
            return "ADJ_NA"
        if first.pos1 == "副詞" and (l_pos1 in ("助詞", "副詞", "接尾辞")):
            return "ONO"

    # Heuristic fallback from English gloss + Japanese morphology
    if en_low.startswith("to ") and len(hira) >= 2:
        if hira.endswith("する"):
            return "VS"
        if hira[-1] in GODAN_ROWS:
            if hira.endswith("る") and len(hira) >= 3 and hira[-2] in "いきしちにひみりぎじぢびぴえけせてねへめれげぜでべぺ":
                return "V1"
            return "V5"
    if surface.endswith("い") and ("(adj" in en_low or "adj." in en_low) and not surface.endswith("きれい"):
        return "ADJ_I"
    if "(na-adj" in en_low or "na-adj" in en_low:
        return "ADJ_NA"
    if "(adv" in en_low or "adverb" in en_low or "onomatopo" in en_low:
        return "ONO"

    return "NOUN"


# ==================== Load Existing v3 Curated Snapshot ====================
def ensure_v3_snapshot() -> Path:
    RAW_DIR.mkdir(parents=True, exist_ok=True)
    if not V3_BACKUP_DB.exists():
        if not V3_ASSET_DB.exists():
            raise FileNotFoundError(
                f"Neither {V3_ASSET_DB} nor {V3_BACKUP_DB} exists. Cannot preserve v3 curated IDs."
            )
        shutil.copy2(V3_ASSET_DB, V3_BACKUP_DB)
        print(f"Snapshotted v3 curated DB -> {V3_BACKUP_DB}")
    return V3_BACKUP_DB


def load_v3_curated(v3_db: Path):
    conn = sqlite3.connect(str(v3_db))
    kana = conn.execute("SELECT * FROM kana_items ORDER BY sort_order ASC").fetchall()
    groups = conn.execute("SELECT * FROM study_groups ORDER BY dimension ASC, sort_order ASC").fetchall()
    vocab = conn.execute("SELECT * FROM vocab_entries").fetchall()
    conn.close()
    return kana, groups, vocab


# ==================== Clean Expression & Reading ====================
PAREN_NOTE_RE = re.compile(r"\s*[（(][^）)]*[）)]\s*")


def clean_tanos_field(raw: str) -> str:
    text = raw.strip().strip('"').strip()
    # Keep primary variant if separated by / or ; or 、
    for sep in ("；", ";", "、", "/", "・"):
        if sep in text and not text.startswith(sep):
            text = text.split(sep)[0].strip()
    text = PAREN_NOTE_RE.sub("", text).strip()
    return text


def build_v4_database() -> None:
    ensure_raw_sources()
    v3_path = ensure_v3_snapshot()
    v3_kana, v3_groups, v3_vocab = load_v3_curated(v3_path)
    exact_accents, reading_accents = load_kanjium_accents(KANJIUM_DIR / "accents.txt")
    tagger = fugashi.Tagger()

    # Build lookup of Tanos English meanings so we can also backfill meaning_en on v3 curated entries
    tanos_rows_by_level: Dict[int, List[Tuple[str, str, str]]] = {}
    tanos_en_lookup: Dict[Tuple[str, str], str] = {}
    for lvl in (5, 4, 3, 2, 1):
        csv_file = TANOS_DIR / f"n{lvl}.csv"
        rows: List[Tuple[str, str, str]] = []
        with csv_file.open("r", encoding="utf-8-sig", newline="") as f:
            reader = csv.DictReader(f)
            for row in reader:
                expr = clean_tanos_field(row.get("expression") or "")
                read = clean_tanos_field(row.get("reading") or "")
                meaning_en = (row.get("meaning") or "").strip()
                if not expr and not read:
                    continue
                if not read:
                    read = expr
                if not expr:
                    expr = read
                # Normalize reading to hiragana if expression is kana-only or reading has katakana
                hira_read = katakana_to_hiragana(read)
                # Keep kanji empty if expression is purely kana identical to reading
                kanji = "" if expr == read or katakana_to_hiragana(expr) == hira_read else expr
                if expr != hira_read and KANA_ONLY_RE.match(expr):
                    # Katakana loanword: display katakana in kanji column so UI renders Katakana properly
                    kanji = expr
                rows.append((kanji, hira_read, meaning_en))
                key = (kanji or hira_read, hira_read)
                if key not in tanos_en_lookup and meaning_en:
                    tanos_en_lookup[key] = meaning_en
        tanos_rows_by_level[lvl] = rows

    # Prepare output database
    DB_DIR.mkdir(parents=True, exist_ok=True)
    if OUT_V4_DB.exists():
        OUT_V4_DB.unlink()

    conn = sqlite3.connect(str(OUT_V4_DB))
    cur = conn.cursor()

    # Exact Room v4 DDL (matches ContentEntities.kt)
    cur.executescript(
        f"""
        PRAGMA user_version = {SCHEMA_VERSION};

        CREATE TABLE `kana_items` (
            `stable_id` TEXT NOT NULL,
            `hiragana` TEXT NOT NULL,
            `katakana` TEXT NOT NULL,
            `romaji` TEXT NOT NULL,
            `category` TEXT NOT NULL,
            `row_group` TEXT NOT NULL,
            `sort_order` INTEGER NOT NULL,
            `origin_mnemonic` TEXT NOT NULL,
            `sample_word` TEXT NOT NULL,
            `stroke_guide_hiragana` TEXT NOT NULL,
            `stroke_guide_katakana` TEXT NOT NULL,
            PRIMARY KEY(`stable_id`)
        );

        CREATE TABLE `vocab_entries` (
            `stable_id` TEXT NOT NULL,
            `kanji` TEXT NOT NULL,
            `reading` TEXT NOT NULL,
            `romaji` TEXT NOT NULL,
            `meaning_zh` TEXT NOT NULL,
            `meaning_en` TEXT NOT NULL,
            `pos_code` TEXT NOT NULL,
            `pos_label` TEXT NOT NULL,
            `context_code` TEXT NOT NULL,
            `context_label` TEXT NOT NULL,
            `jlpt_level` INTEGER NOT NULL,
            `pitch_accent` INTEGER,
            `conjugations_pipe` TEXT NOT NULL,
            `example_ja` TEXT NOT NULL,
            `example_cloze` TEXT NOT NULL,
            `example_zh` TEXT NOT NULL,
            `memory_tip` TEXT NOT NULL,
            `enrich_status` TEXT NOT NULL,
            `enrich_error` TEXT NOT NULL,
            PRIMARY KEY(`stable_id`)
        );

        CREATE INDEX `index_vocab_entries_jlpt_level` ON `vocab_entries` (`jlpt_level`);
        CREATE INDEX `index_vocab_entries_pos_code` ON `vocab_entries` (`pos_code`);
        CREATE INDEX `index_vocab_entries_context_code` ON `vocab_entries` (`context_code`);
        CREATE INDEX `index_vocab_entries_enrich_status` ON `vocab_entries` (`enrich_status`);

        CREATE TABLE `study_groups` (
            `group_code` TEXT NOT NULL,
            `dimension` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `subtitle` TEXT NOT NULL,
            `stage_tag` TEXT NOT NULL,
            `sort_order` INTEGER NOT NULL,
            PRIMARY KEY(`group_code`)
        );
        """
    )

    # 1. Insert 92 preserved v3 Kana + 12 extra voiced/semi-voiced youon = 104 Kana
    for row in v3_kana:
        cur.execute("INSERT INTO kana_items VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)", row)
    for row in EXTRA_YOUON_12:
        cur.execute("INSERT INTO kana_items VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)", row)

    # 2. Insert all 25 study groups (18 Contexts + 7 POS)
    for group in v3_groups:
        cur.execute("INSERT INTO study_groups VALUES (?, ?, ?, ?, ?, ?)", group)

    # 3. Preserve ALL 612 existing v3 curated vocab cards verbatim (exact stable_id, enrich_status='curated')
    seen_keys = set()
    curated_count = 0
    for row in v3_vocab:
        (
            stable_id, kanji, reading, romaji, meaning_zh,
            pos_code, pos_label, context_code, context_label,
            jlpt_level, pitch_accent, conjugations_pipe,
            example_ja, example_cloze, example_zh, memory_tip
        ) = row
        hira_read = katakana_to_hiragana(reading)
        dedup_key = (kanji or hira_read, hira_read)
        seen_keys.add(dedup_key)
        # Also mark bare suru-stem / suru-verb pair to avoid redundant duplicates with Tanos
        if kanji.endswith("する") and hira_read.endswith("する"):
            seen_keys.add((kanji[:-2], hira_read[:-2]))

        meaning_en = tanos_en_lookup.get(dedup_key, "")
        cur.execute(
            """
            INSERT INTO vocab_entries VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """,
            (
                stable_id, kanji, reading, romaji, meaning_zh, meaning_en,
                pos_code, pos_label, context_code, context_label,
                jlpt_level, pitch_accent, conjugations_pipe,
                example_ja, example_cloze, example_zh, memory_tip,
                "curated", ""
            ),
        )
        curated_count += 1

    # 4. Ingest Tanos open-anki-jlpt-decks in N5 -> N4 -> N3 -> N2 -> N1 order (lowest level wins!)
    imported_count = 0
    pitch_hits = 0
    for lvl in (5, 4, 3, 2, 1):
        seq = 0
        for kanji, hira_read, meaning_en in tanos_rows_by_level[lvl]:
            dedup_key = (kanji or hira_read, hira_read)
            if dedup_key in seen_keys:
                continue
            seen_keys.add(dedup_key)

            seq += 1
            stable_id = f"v_tanos_n{lvl}_{seq:04d}"
            romaji = kana_to_romaji(hira_read)
            pos_code = classify_pos(tagger, kanji, hira_read, meaning_en)
            pos_label = POS_LABELS[pos_code]
            pitch_accent = lookup_pitch(kanji, hira_read, exact_accents, reading_accents)
            if pitch_accent is not None:
                pitch_hits += 1
            conjugations = generate_conjugations(kanji, hira_read, pos_code)

            cur.execute(
                """
                INSERT INTO vocab_entries VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                (
                    stable_id, kanji, hira_read, romaji,
                    "",             # meaning_zh (to be enriched by DeepSeek)
                    meaning_en,     # meaning_en (Tanos open-source gloss)
                    pos_code, pos_label,
                    "", "",         # context_code / context_label (assigned by DeepSeek from 18 whitelist)
                    lvl, pitch_accent, conjugations,
                    "", "", "", "", # example_ja / example_cloze / example_zh / memory_tip
                    "pending", ""
                ),
            )
            imported_count += 1

    conn.commit()
    conn.execute("VACUUM")

    # Summary statistics
    total_kana = cur.execute("SELECT COUNT(*) FROM kana_items").fetchone()[0]
    total_vocab = cur.execute("SELECT COUNT(*) FROM vocab_entries").fetchone()[0]
    jlpt_dist = cur.execute(
        "SELECT jlpt_level, COUNT(*) FROM vocab_entries GROUP BY jlpt_level ORDER BY jlpt_level DESC"
    ).fetchall()
    pos_dist = cur.execute(
        "SELECT pos_code, COUNT(*) FROM vocab_entries GROUP BY pos_code ORDER BY COUNT(*) DESC"
    ).fetchall()
    status_dist = cur.execute(
        "SELECT enrich_status, COUNT(*) FROM vocab_entries GROUP BY enrich_status"
    ).fetchall()
    pitch_non_null = cur.execute(
        "SELECT COUNT(*) FROM vocab_entries WHERE pitch_accent IS NOT NULL"
    ).fetchone()[0]
    conn.close()

    # Remove old v3 asset DB so APK does not ship duplicate assets (snapshot remains in data/raw/)
    if V3_ASSET_DB.exists():
        V3_ASSET_DB.unlink()

    size_mb = OUT_V4_DB.stat().st_size / (1024.0 * 1024.0)
    print(f"\n=== Generated {OUT_V4_DB} (Room v{SCHEMA_VERSION}, {size_mb:.2f} MB) ===")
    print(f"Kana items   : {total_kana} (preserved 92 + added 12 voiced/semi-voiced youon)")
    print(f"Total vocab  : {total_vocab} (curated={curated_count}, newly imported={imported_count})")
    print(f"By JLPT      : " + ", ".join(f"N{lvl}={cnt}" for lvl, cnt in jlpt_dist))
    print(f"By POS       : " + ", ".join(f"{p}={cnt}" for p, cnt in pos_dist))
    print(f"By Status    : " + ", ".join(f"{s}={cnt}" for s, cnt in status_dist))
    print(f"Pitch Accent : {pitch_non_null}/{total_vocab} ({pitch_non_null * 100.0 / total_vocab:.1f}% matched; new={pitch_hits}/{imported_count})")


if __name__ == "__main__":
    build_v4_database()
