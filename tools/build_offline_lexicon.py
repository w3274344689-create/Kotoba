#!/usr/bin/env python3
"""
Kotoba One-Click Offline Lexicon Builder & Open-Source Importer
---------------------------------------------------------------
Generates the Room pre-populated read-only SQLite content database:
  app/src/main/assets/databases/kotoba_content_v2.db

Features:
  1. Built-in 92 Kana (46 Seion + 25 Dakuon/Handakuon + 21 Youon) with vector stroke guides
  2. Built-in 303 curated JLPT N5/N4 core words across 12 Contexts & 7 POS groups
  3. Automatic Japanese verb/adjective conjugation generator (ます/て/ない/た形) & Romaji engine
  4. Optional one-click bulk import from CSV or jmdict-simplified JSON (--import-csv / --import-jmdict-json)
"""

import argparse
import csv
import json
import sqlite3
from pathlib import Path
from typing import Dict, List, Optional, Tuple

from lexicon_seed_n2_n1 import CURATED_VOCAB_N1, CURATED_VOCAB_N2
from lexicon_seed_n3_n1 import CURATED_VOCAB_N3, STUDY_GROUPS_N3_N1
from lexicon_seed_v2 import CURATED_VOCAB_V2, STUDY_GROUPS_V2

ROOT = Path(__file__).resolve().parent.parent
DB_DIR = ROOT / "app" / "src" / "main" / "assets" / "databases"
OUT_DB = DB_DIR / "kotoba_content_v3.db"
OLD_DBS = [DB_DIR / "kotoba_content_v1.db", DB_DIR / "kotoba_content_v2.db"]
SCHEMA_VERSION = 3

ALL_STUDY_GROUPS = list(STUDY_GROUPS_V2) + list(STUDY_GROUPS_N3_N1)
ALL_CURATED_VOCAB = (
    list(CURATED_VOCAB_V2)
    + list(CURATED_VOCAB_N3)
    + list(CURATED_VOCAB_N2)
    + list(CURATED_VOCAB_N1)
)

POS_LABELS = {
    "V5": "五段动词",
    "V1": "一段动词",
    "VS": "サ变动词",
    "ADJ_I": "い形容词",
    "ADJ_NA": "な形容词",
    "NOUN": "名词",
    "ONO": "拟声拟态词",
}

CONTEXT_LABELS = {g[0]: g[2] for g in ALL_STUDY_GROUPS if g[1] == "CONTEXT"}

# ==================== Romaji Converter ====================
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
    "びゃ": "bya", "びゅ": "byu", "びょ": "byo",
    "ぴゃ": "pya", "ぴゅ": "pyu", "ぴょ": "pyo",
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
}


def katakana_to_hiragana(text: str) -> str:
    out = []
    for ch in text:
        code = ord(ch)
        if 0x30A1 <= code <= 0x30F6:
            out.append(chr(code - 0x60))
        else:
            out.append(ch)
    return "".join(out)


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


# ==================== Japanese Automatic Conjugator ====================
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
    elif pos_code == "VS" and base.endswith("する") and len(base) >= 3:
        stem = base[:-2]
        return f"ます形: {stem}します|て形: {stem}して|ない形: {stem}しない|名词形: {stem}"
    elif pos_code == "ADJ_I" and base.endswith("い") and len(base) >= 2:
        if base in ("いい", "良い"):
            return "否定: よくない|过去: よかった|副词: よく"
        stem = base[:-1]
        return f"否定: {stem}くない|过去: {stem}かった|副词: {stem}く"
    elif pos_code == "ADJ_NA":
        return f"修饰名词: {base}な〜|否定: {base}ではない|副词: {base}に"
    elif pos_code == "ONO":
        return f"搭配: {base}する / {base}と"
    return ""


# ==================== Vector Stroke Guides & Kana Table ====================
STROKES_H = {
    "あ": "0.22,0.28 0.72,0.25; 0.46,0.14 0.44,0.52 0.48,0.82; 0.64,0.42 0.46,0.72 0.25,0.78 0.24,0.56 0.50,0.44 0.76,0.56 0.70,0.82",
    "い": "0.28,0.24 0.26,0.62 0.34,0.78 0.44,0.66; 0.66,0.28 0.76,0.52 0.72,0.72",
    "う": "0.40,0.18 0.60,0.24; 0.28,0.46 0.56,0.36 0.70,0.52 0.58,0.76 0.42,0.86",
    "え": "0.38,0.18 0.58,0.24; 0.26,0.42 0.66,0.38 0.26,0.80 0.46,0.64 0.62,0.78 0.78,0.76",
    "お": "0.22,0.34 0.56,0.30; 0.40,0.16 0.40,0.78 0.24,0.74 0.30,0.56 0.56,0.50 0.76,0.62 0.68,0.82; 0.66,0.24 0.78,0.34",
    "か": "0.20,0.42 0.54,0.36 0.50,0.76 0.38,0.70; 0.40,0.18 0.24,0.78; 0.66,0.30 0.80,0.52",
    "き": "0.24,0.30 0.72,0.24; 0.22,0.50 0.74,0.44; 0.44,0.16 0.58,0.62; 0.30,0.72 0.46,0.82 0.68,0.78",
    "く": "0.62,0.18 0.30,0.50 0.64,0.84",
    "け": "0.26,0.22 0.22,0.60 0.30,0.78; 0.46,0.38 0.78,0.34; 0.62,0.18 0.62,0.66 0.50,0.84",
    "こ": "0.30,0.28 0.68,0.28 0.60,0.36; 0.26,0.66 0.44,0.78 0.74,0.74",
    "さ": "0.24,0.36 0.74,0.30; 0.44,0.16 0.62,0.60; 0.30,0.70 0.48,0.82 0.68,0.78",
    "し": "0.34,0.18 0.34,0.68 0.46,0.82 0.72,0.68",
    "す": "0.20,0.28 0.78,0.26; 0.54,0.14 0.54,0.58 0.40,0.62 0.36,0.46 0.52,0.44 0.56,0.70 0.42,0.86",
    "せ": "0.18,0.44 0.80,0.38; 0.64,0.18 0.62,0.56 0.52,0.54; 0.36,0.22 0.36,0.72 0.54,0.80 0.74,0.76",
    "そ": "0.32,0.22 0.64,0.20 0.26,0.48 0.72,0.42 0.44,0.62 0.46,0.80 0.66,0.84",
    "た": "0.20,0.32 0.54,0.28; 0.38,0.16 0.24,0.80; 0.52,0.48 0.76,0.46; 0.52,0.72 0.66,0.80 0.78,0.78",
    "ち": "0.24,0.30 0.72,0.26; 0.46,0.16 0.34,0.56 0.62,0.48 0.74,0.64 0.58,0.82 0.38,0.84",
    "つ": "0.20,0.42 0.56,0.28 0.78,0.46 0.68,0.72 0.44,0.82",
    "て": "0.20,0.30 0.76,0.24 0.46,0.54 0.48,0.76 0.70,0.82",
    "と": "0.36,0.18 0.46,0.52; 0.70,0.36 0.34,0.62 0.42,0.80 0.74,0.78",
    "な": "0.20,0.32 0.52,0.28; 0.38,0.16 0.24,0.68; 0.62,0.28 0.78,0.38; 0.64,0.48 0.64,0.76 0.46,0.80 0.46,0.66 0.74,0.74",
    "に": "0.26,0.22 0.22,0.60 0.30,0.78; 0.48,0.36 0.74,0.34; 0.48,0.68 0.64,0.76 0.78,0.74",
    "の": "0.52,0.28 0.42,0.66 0.24,0.72 0.22,0.46 0.48,0.26 0.76,0.44 0.72,0.74 0.54,0.84",
    "は": "0.24,0.22 0.22,0.64 0.30,0.78; 0.46,0.36 0.78,0.34; 0.64,0.18 0.64,0.76 0.46,0.78 0.46,0.62 0.76,0.74",
    "ま": "0.24,0.30 0.74,0.28; 0.28,0.48 0.70,0.46; 0.50,0.16 0.50,0.78 0.32,0.80 0.32,0.66 0.72,0.74",
    "や": "0.20,0.46 0.54,0.32 0.78,0.44 0.70,0.66 0.56,0.64; 0.48,0.18 0.58,0.28; 0.34,0.24 0.46,0.82",
    "ら": "0.38,0.18 0.58,0.26; 0.32,0.34 0.28,0.58 0.58,0.48 0.74,0.62 0.60,0.82 0.38,0.84",
    "わ": "0.34,0.16 0.34,0.84; 0.20,0.38 0.44,0.34 0.22,0.66 0.54,0.38 0.78,0.52 0.68,0.80",
    "ん": "0.50,0.18 0.22,0.82 0.46,0.56 0.60,0.78 0.78,0.72",
}

STROKES_K = {
    "ア": "0.22,0.26 0.78,0.26 0.58,0.48; 0.50,0.40 0.44,0.66 0.28,0.84",
    "イ": "0.68,0.20 0.26,0.54; 0.52,0.40 0.52,0.84",
    "ウ": "0.50,0.16 0.50,0.32; 0.24,0.32 0.24,0.52; 0.24,0.32 0.76,0.32 0.64,0.64 0.38,0.84",
    "エ": "0.26,0.28 0.74,0.28; 0.50,0.28 0.50,0.76; 0.18,0.76 0.82,0.76",
    "オ": "0.20,0.34 0.80,0.34; 0.56,0.16 0.56,0.84 0.44,0.76; 0.54,0.36 0.22,0.74",
    "カ": "0.22,0.36 0.74,0.36 0.68,0.80 0.54,0.74; 0.48,0.16 0.24,0.82",
    "キ": "0.24,0.36 0.74,0.30; 0.20,0.58 0.78,0.52; 0.44,0.16 0.56,0.84",
    "ク": "0.42,0.18 0.24,0.48; 0.38,0.30 0.72,0.30 0.56,0.64 0.30,0.84",
    "コ": "0.24,0.28 0.74,0.28 0.74,0.74; 0.24,0.74 0.74,0.74",
    "サ": "0.20,0.38 0.80,0.38; 0.36,0.20 0.36,0.58; 0.64,0.18 0.64,0.58 0.44,0.84",
    "シ": "0.26,0.26 0.38,0.34; 0.20,0.46 0.34,0.54; 0.28,0.80 0.60,0.62 0.80,0.32",
    "ス": "0.26,0.26 0.72,0.26 0.50,0.58 0.22,0.82; 0.54,0.56 0.78,0.82",
    "タ": "0.44,0.18 0.24,0.48; 0.40,0.28 0.74,0.28 0.56,0.62 0.28,0.84; 0.38,0.44 0.58,0.56",
    "ツ": "0.24,0.24 0.32,0.42; 0.46,0.20 0.52,0.38; 0.78,0.26 0.62,0.62 0.34,0.84",
    "テ": "0.28,0.24 0.72,0.24; 0.20,0.44 0.80,0.44; 0.52,0.44 0.48,0.70 0.34,0.84",
    "ト": "0.42,0.18 0.42,0.84; 0.44,0.44 0.74,0.58",
    "ノ": "0.68,0.22 0.52,0.56 0.26,0.82",
    "ン": "0.24,0.28 0.40,0.38; 0.24,0.78 0.58,0.62 0.80,0.32",
}
DEFAULT_STROKE = "0.25,0.28 0.75,0.28; 0.50,0.18 0.50,0.82"

KANA_ROWS = [
    # SEION (46)
    ("あ", "ア", "a", "SEION", "あ行", "平假名源自「安」草书，片假名源自「阿」左部", "あい (愛) 爱"),
    ("い", "イ", "i", "SEION", "あ行", "平假名源自「以」，片假名源自「伊」单人旁", "いえ (家) 家"),
    ("う", "ウ", "u", "SEION", "あ行", "平/片假名均源自「宇」字宝盖头", "うみ (海) 大海"),
    ("え", "エ", "e", "SEION", "あ行", "平假名源自「衣」，片假名源自「江」右部", "えき (駅) 车站"),
    ("お", "オ", "o", "SEION", "あ行", "平/片假名均源自「於」字", "おちゃ (お茶) 茶"),
    ("か", "カ", "ka", "SEION", "か行", "平/片假名均源自「加」字左半部「力」", "かさ (傘) 雨伞"),
    ("き", "キ", "ki", "SEION", "か行", "源自「幾」，形似两道齿的钥匙 (key)", "き (木) 树木"),
    ("く", "ク", "ku", "SEION", "か行", "源自「久」，像张开的鸟嘴发出 ku 声", "くも (雲) 云朵"),
    ("け", "ケ", "ke", "SEION", "か行", "平假名源自「計」，片假名源自「介」", "けさ (今朝) 今早"),
    ("こ", "コ", "ko", "SEION", "か行", "源自「己」，上下两笔呼应", "こえ (声) 声音"),
    ("さ", "サ", "sa", "SEION", "さ行", "平假名源自「左」，片假名源自「散」草字头", "さくら (桜) 樱花"),
    ("し", "シ", "shi", "SEION", "さ行", "平假名源自「之」，形似弯弯吸管", "しお (塩) 食盐"),
    ("す", "ス", "su", "SEION", "さ行", "平假名源自「寸」，片假名源自「須」", "すし (寿司) 寿司"),
    ("せ", "セ", "se", "SEION", "さ行", "平/片假名均源自「世」字简化", "せかい (世界) 世界"),
    ("そ", "ソ", "so", "SEION", "さ行", "平/片假名均源自「曾」字上部", "そら (空) 天空"),
    ("た", "タ", "ta", "SEION", "た行", "平假名源自「太」，片假名源自「多」半边", "たべる (食べる) 吃"),
    ("ち", "チ", "chi", "SEION", "た行", "平假名源自「知」，片假名源自「千」", "ちず (地図) 地图"),
    ("つ", "ツ", "tsu", "SEION", "た行", "平/片假名源自「川」，平假名像卷起的海浪", "つき (月) 月亮"),
    ("て", "テ", "te", "SEION", "た行", "平/片假名均源自「天」字", "てがみ (手紙) 信件"),
    ("と", "ト", "to", "SEION", "た行", "平/片假名源自「止」，片假名像「卜」字", "とり (鳥) 小鸟"),
    ("な", "ナ", "na", "SEION", "な行", "平/片假名均源自「奈」字头部", "なつ (夏) 夏天"),
    ("に", "ニ", "ni", "SEION", "な行", "平假名源自「仁」，片假名源自「二」", "にく (肉) 肉类"),
    ("ぬ", "ヌ", "nu", "SEION", "な行", "平/片假名均源自「奴」字（注意末笔打圈）", "いぬ (犬) 小狗"),
    ("ね", "ネ", "ne", "SEION", "な行", "平/片假名均源自「祢」，片假名即示字旁", "ねこ (猫) 小猫"),
    ("の", "ノ", "no", "SEION", "な行", "源自「乃」，一笔顺滑画圆，最常用助词", "のむ (飲む) 喝"),
    ("は", "ハ", "ha", "SEION", "は行", "平假名源自「波」，片假名源自「八」", "はな (花) 花朵"),
    ("ひ", "ヒ", "hi", "SEION", "は行", "平/片假名源自「比」，平假名像微笑的嘴", "ひと (人) 人"),
    ("ふ", "フ", "fu", "SEION", "は行", "平/片假名源自「不」，注意清唇擦音不咬唇", "ふゆ (冬) 冬天"),
    ("へ", "ヘ", "he", "SEION", "は行", "源自「部」右耳旁，平片假名几乎同形如山峰", "へや (部屋) 房间"),
    ("ほ", "ホ", "ho", "SEION", "は行", "平/片假名源自「保」，比「は」多一横", "ほし (星) 星星"),
    ("ま", "マ", "ma", "SEION", "ま行", "平/片假名源自「末」，两横一竖收圈", "まち (町) 街道/小镇"),
    ("み", "ミ", "mi", "SEION", "ま行", "平假名源自「美」，片假名源自「三」", "みず (水) 水"),
    ("む", "ム", "mu", "SEION", "ま行", "平假名源自「武」，片假名源自「牟」上部", "むら (村) 村庄"),
    ("め", "メ", "me", "SEION", "ま行", "平/片假名均源自「女」字（比「ぬ」少圈）", "め (目) 眼睛"),
    ("も", "モ", "mo", "SEION", "ま行", "平/片假名均源自「毛」字", "もり (森) 森林"),
    ("や", "ヤ", "ya", "SEION", "や行", "平/片假名均源自「也」字", "やま (山) 山"),
    ("ゆ", "ユ", "yu", "SEION", "や行", "平/片假名均源自「由」字，平假名像小鱼", "ゆき (雪) 雪"),
    ("よ", "ヨ", "yo", "SEION", "や行", "平/片假名均源自「与」字", "よる (夜) 夜晚"),
    ("ら", "ラ", "ra", "SEION", "ら行", "平/片假名均源自「良」字", "らいねん (来年) 明年"),
    ("り", "リ", "ri", "SEION", "ら行", "平/片假名均源自「利」字立刀旁", "りんご (林檎) 苹果"),
    ("る", "ル", "ru", "SEION", "ら行", "平假名源自「留」，片假名源自「流」下部", "るす (留守) 不在家"),
    ("れ", "レ", "re", "SEION", "ら行", "平/片假名均源自「礼」字右部", "れきし (歴史) 历史"),
    ("ろ", "ロ", "ro", "SEION", "ら行", "平/片假名均源自「呂」，比「る」结尾不打圈", "ろく (六) 数字六"),
    ("わ", "ワ", "wa", "SEION", "わ行", "平/片假名源自「和」，圆润收尾", "わたし (私) 我"),
    ("を", "ヲ", "wo", "SEION", "わ行", "源自「遠」/「乎」，现代日语专作宾格助词", "ほんをよむ (本を読む) 读书"),
    ("ん", "ン", "n", "SEION", "拨音", "源自「无」/「尔」，拨音不能单独作词首", "にほん (日本) 日本"),
    # DAKUON & HANDAKUON (25)
    ("が", "ガ", "ga", "DAKUON", "が行", "か + 浊音点 ゛，声带振动", "がっこう (学校) 学校"),
    ("ぎ", "ギ", "gi", "DAKUON", "が行", "き + 浊音点 ゛", "ぎんこう (銀行) 银行"),
    ("ぐ", "グ", "gu", "DAKUON", "が行", "く + 浊音点 ゛", "ぐあい (具合) 身体状况"),
    ("げ", "ゲ", "ge", "DAKUON", "が行", "け + 浊音点 ゛", "げんき (元気) 有精神"),
    ("ご", "ゴ", "go", "DAKUON", "が行", "こ + 浊音点 ゛", "ごはん (ご飯) 米饭"),
    ("ざ", "ザ", "za", "DAKUON", "ざ行", "さ + 浊音点 ゛", "ざっし (雑誌) 杂志"),
    ("じ", "ジ", "ji", "DAKUON", "ざ行", "し + 浊音点 ゛，最常用的 ji 写法", "じかん (時間) 时间"),
    ("ず", "ズ", "zu", "DAKUON", "ざ行", "す + 浊音点 ゛", "ちず (地図) 地图"),
    ("ぜ", "ゼ", "ze", "DAKUON", "ざ行", "せ + 浊音点 ゛", "ぜんぶ (全部) 全部"),
    ("ぞ", "ゾ", "zo", "DAKUON", "ざ行", "そ + 浊音点 ゛", "かぞく (家族) 家人"),
    ("だ", "ダ", "da", "DAKUON", "だ行", "た + 浊音点 ゛", "だいがく (大学) 大学"),
    ("ぢ", "ヂ", "ji", "DAKUON", "だ行", "ち + 浊音点 ゛，仅用于连浊/同音重复", "はなぢ (鼻血) 鼻血"),
    ("づ", "ヅ", "zu", "DAKUON", "だ行", "つ + 浊音点 ゛，常用于连浊", "つづく (続く) 继续"),
    ("で", "デ", "de", "DAKUON", "だ行", "て + 浊音点 ゛", "でんしゃ (電車) 电车"),
    ("ど", "ド", "do", "DAKUON", "だ行", "と + 浊音点 ゛", "まど (窓) 窗户"),
    ("ば", "バ", "ba", "DAKUON", "ば行", "は + 浊音点 ゛", "ばんごはん (晩ご飯) 晚饭"),
    ("び", "ビ", "bi", "DAKUON", "ば行", "ひ + 浊音点 ゛", "びょういん (病院) 医院"),
    ("ぶ", "ブ", "bu", "DAKUON", "ば行", "ふ + 浊音点 ゛", "ぶたにく (豚肉) 猪肉"),
    ("べ", "ベ", "be", "DAKUON", "ば行", "へ + 浊音点 ゛", "べんきょう (勉強) 学习"),
    ("ぼ", "ボ", "bo", "DAKUON", "ば行", "ほ + 浊音点 ゛", "ぼうし (帽子) 帽子"),
    ("ぱ", "パ", "pa", "DAKUON", "ぱ行", "は + 半浊音圈 ゜（清双唇爆破音）", "パン 面包"),
    ("ぴ", "ピ", "pi", "DAKUON", "ぱ行", "ひ + 半浊音圈 ゜", "ピアノ 钢琴"),
    ("ぷ", "プ", "pu", "DAKUON", "ぱ行", "ふ + 半浊音圈 ゜", "プール 游泳池"),
    ("ぺ", "ペ", "pe", "DAKUON", "ぱ行", "へ + 半浊音圈 ゜", "ペン 钢笔"),
    ("ぽ", "ポ", "po", "DAKUON", "ぱ行", "ほ + 半浊音圈 ゜", "さんぽ (散歩) 散步"),
    # YOUON (21)
    ("きゃ", "キャ", "kya", "YOUON", "きゃ行", "き + 小写ゃ，拼成一拍", "きゃく (客) 客人"),
    ("きゅ", "キュ", "kyu", "YOUON", "きゃ行", "き + 小写ゅ，拼成一拍", "ぎゅうにゅう (牛乳) 牛奶"),
    ("きょ", "キョ", "kyo", "YOUON", "きゃ行", "き + 小写ょ，拼成一拍", "きょう (今日) 今天"),
    ("しゃ", "シャ", "sha", "YOUON", "しゃ行", "し + 小写ゃ，拼成一拍", "しゃしん (写真) 照片"),
    ("しゅ", "シュ", "shu", "YOUON", "しゃ行", "し + 小写ゅ，拼成一拍", "しゅみ (趣味) 爱好"),
    ("しょ", "ショ", "sho", "YOUON", "しゃ行", "し + 小写ょ，拼成一拍", "としょかん (図書館) 图书馆"),
    ("ちゃ", "チャ", "cha", "YOUON", "ちゃ行", "ち + 小写ゃ，拼成一拍", "おちゃ (お茶) 茶"),
    ("ちゅ", "チュ", "chu", "YOUON", "ちゃ行", "ち + 小写ゅ，拼成一拍", "ちゅうごく (中国) 中国"),
    ("ちょ", "チョ", "cho", "YOUON", "ちゃ行", "ち + 小写ょ，拼成一拍", "ちょっと 一点儿"),
    ("にゃ", "ニャ", "nya", "YOUON", "にゃ行", "に + 小写ゃ，像小猫叫声", "にゃんこ 小猫咪"),
    ("にゅ", "ニュ", "nyu", "YOUON", "にゃ行", "に + 小写ゅ", "ニュース 新闻"),
    ("にょ", "ニョ", "nyo", "YOUON", "にゃ行", "に + 小写ょ", "にょうぼう (女房) 妻子"),
    ("ひゃ", "ヒャ", "hya", "YOUON", "ひゃ行", "ひ + 小写ゃ", "ひゃく (百) 一百"),
    ("ひゅ", "ヒュ", "hyu", "YOUON", "ひゃ行", "ひ + 小写ゅ", "ヒューマン 人类"),
    ("ひょ", "ヒョ", "hyo", "YOUON", "ひゃ行", "ひ + 小写ょ", "ひょう (表) 表格"),
    ("みゃ", "ミャ", "mya", "YOUON", "みゃ行", "み + 小写ゃ", "みゃく (脈) 脉搏"),
    ("みゅ", "ミュ", "myu", "YOUON", "みゃ行", "み + 小写ゅ", "ミュージック 音乐"),
    ("みょ", "ミョ", "myo", "YOUON", "みゃ行", "み + 小写ょ", "みょうじ (名字) 姓氏"),
    ("りゃ", "リャ", "rya", "YOUON", "りゃ行", "り + 小写ゃ", "りゃくご (略語) 缩略语"),
    ("りゅ", "リュ", "ryu", "YOUON", "りゃ行", "り + 小写ゅ", "りゅうがく (留学) 留学"),
    ("りょ", "リョ", "ryo", "YOUON", "りゃ行", "り + 小写ょ", "りょこう (旅行) 旅行"),
]


# ==================== External Open-Source Importers ====================
def map_jmdict_pos(tags: List[str]) -> str:
    joined = " ".join(tags).lower()
    if any(t.startswith("v5") for t in tags):
        return "V5"
    if "v1" in tags:
        return "V1"
    if "vs" in tags or "vs-i" in tags or "vs-s" in tags:
        return "VS"
    if "adj-i" in tags or "adj-ix" in tags:
        return "ADJ_I"
    if "adj-na" in tags:
        return "ADJ_NA"
    if "on-mim" in tags or "adv" in tags:
        return "ONO"
    if "n" in tags or "noun" in joined:
        return "NOUN"
    return "NOUN"


def infer_context_code(meaning: str) -> str:
    m = meaning.lower()
    rules = [
        ("konbini", ["店", "买", "钱", "袋", "便当", "付", "找零", "免费"]),
        ("train", ["车", "站", "铁", "乘", "驾", "交通", "路", "红绿灯"]),
        ("food", ["吃", "喝", "菜", "饭", "茶", "鱼", "肉", "甜", "辣", "味道"]),
        ("daily", ["学", "书", "考", "课", "词", "读", "写", "校", "题"]),
        ("weather", ["雨", "雪", "风", "晴", "阴", "冷", "热", "夏", "冬", "季"]),
        ("home", ["房", "家", "门", "窗", "洗", "睡", "起", "扫", "灯", "钥匙"]),
        ("travel", ["旅", "酒店", "机", "照", "地图", "温泉", "景", "预订"]),
        ("shopping", ["衣", "穿", "脱", "鞋", "帽", "贵", "便宜", "色", "尺码"]),
        ("work", ["公司", "工作", "会议", "联系", "确认", "计划", "加班", "邮件"]),
        ("health", ["病", "医", "药", "痛", "头", "手", "足", "感冒", "健康", "累"]),
        ("social", ["朋友", "家人", "约", "帮", "谢", "歉", "邀请", "送", "借"]),
    ]
    for ctx, kws in rules:
        if any(k in m for k in kws):
            return ctx
    return "emotion"


def load_csv_vocab(csv_path: Path) -> List[Tuple]:
    imported = []
    with csv_path.open("r", encoding="utf-8-sig", newline="") as f:
        reader = csv.DictReader(f)
        for idx, row in enumerate(reader, start=1):
            kanji = (row.get("kanji") or "").strip()
            reading = (row.get("reading") or kanji).strip()
            meaning = (row.get("meaning_zh") or "").strip()
            if not reading or not meaning:
                continue
            pos = (row.get("pos_code") or "NOUN").strip().upper()
            if pos not in POS_LABELS:
                pos = "NOUN"
            ctx = (row.get("context_code") or "").strip().lower()
            if ctx not in CONTEXT_LABELS:
                ctx = infer_context_code(meaning)
            jlpt = int((row.get("jlpt_level") or "4").strip())
            pitch = int((row.get("pitch_accent") or "0").strip())
            ex_ja = (row.get("example_ja") or "").strip()
            ex_zh = (row.get("example_zh") or "").strip()
            cloze_sub = (row.get("cloze_target") or kanji or reading).strip()
            tip = (row.get("memory_tip") or "").strip()
            sid = (row.get("stable_id") or f"v_csv_{idx:04d}_{kana_to_romaji(reading)[:12]}").strip()
            imported.append((sid, kanji, reading, meaning, pos, ctx, jlpt, pitch, ex_ja, cloze_sub, ex_zh, tip))
    return imported


def load_jmdict_simplified_json(json_path: Path, limit: int = 1000) -> List[Tuple]:
    """
    Imports entries from jmdict-simplified JSON (https://github.com/scriptin/jmdict-simplified)
    filtering to common words (common=true) so the offline lexicon stays high-signal.
    """
    data = json.loads(json_path.read_text(encoding="utf-8"))
    words = data.get("words", [])
    imported = []
    for entry in words:
        if len(imported) >= limit:
            break
        k_list = entry.get("kanji", [])
        r_list = entry.get("kana", [])
        is_common = any(k.get("common") for k in k_list) or any(r.get("common") for r in r_list)
        if not is_common or not r_list:
            continue
        kanji = k_list[0]["text"] if k_list else ""
        reading = r_list[0]["text"]
        senses = entry.get("sense", [])
        if not senses:
            continue
        pos = map_jmdict_pos(senses[0].get("partOfSpeech", []))
        glosses = [g.get("text", "") for g in senses[0].get("gloss", []) if g.get("text")]
        if not glosses:
            continue
        meaning = " / ".join(glosses[:3])
        ctx = infer_context_code(meaning)
        sid = f"jmdict_{entry.get('id', len(imported))}"
        imported.append((sid, kanji, reading, meaning, pos, ctx, 3, 0, "", kanji or reading, "", "来自 JMdict 开源词典"))
    return imported


def export_csv_template(path: Path) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    headers = [
        "stable_id", "kanji", "reading", "meaning_zh", "pos_code",
        "context_code", "jlpt_level", "pitch_accent",
        "example_ja", "cloze_target", "example_zh", "memory_tip"
    ]
    sample = [
        [
            "v_custom_001", "頑張る", "がんばる", "加油、努力坚持", "V5",
            "emotion", "4", "3",
            "試験に向けて毎日頑張ります。", "頑張り", "为了考试每天努力加油。",
            "日语最经典鼓劲动词，常见口语「頑張って！」。"
        ],
        [
            "v_custom_002", "新幹線", "しんかんせん", "新干线（高铁）", "NOUN",
            "travel", "4", "3",
            "東京から大阪まで新幹線で行きます。", "新幹線", "从东京坐新干线去大阪。",
            "3型中高调：し↗んか↘んせん。"
        ]
    ]
    with path.open("w", encoding="utf-8-sig", newline="") as f:
        writer = csv.writer(f)
        writer.writerow(headers)
        writer.writerows(sample)
    print(f"Exported CSV template to {path}")


def build_cloze(ex_ja: str, target: str) -> str:
    if not ex_ja:
        return ""
    if target and target in ex_ja:
        return ex_ja.replace(target, "______", 1)
    return ex_ja


def build_db(extra_vocab: List[Tuple]) -> None:
    DB_DIR.mkdir(parents=True, exist_ok=True)
    for old_path in OLD_DBS:
        if old_path.exists():
            old_path.unlink()
    if OUT_DB.exists():
        OUT_DB.unlink()

    conn = sqlite3.connect(str(OUT_DB))
    cur = conn.cursor()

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
            `pos_code` TEXT NOT NULL,
            `pos_label` TEXT NOT NULL,
            `context_code` TEXT NOT NULL,
            `context_label` TEXT NOT NULL,
            `jlpt_level` INTEGER NOT NULL,
            `pitch_accent` INTEGER NOT NULL,
            `conjugations_pipe` TEXT NOT NULL,
            `example_ja` TEXT NOT NULL,
            `example_cloze` TEXT NOT NULL,
            `example_zh` TEXT NOT NULL,
            `memory_tip` TEXT NOT NULL,
            PRIMARY KEY(`stable_id`)
        );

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

    for idx, (h, k, romaji, cat, row_group, origin, sample) in enumerate(KANA_ROWS, start=1):
        stable_id = f"kana_{cat.lower()}_{idx:03d}_{romaji}"
        sg_h = STROKES_H.get(h, STROKES_H.get(h[0], DEFAULT_STROKE))
        sg_k = STROKES_K.get(k, STROKES_K.get(k[0], DEFAULT_STROKE))
        cur.execute(
            "INSERT INTO kana_items VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
            (stable_id, h, k, romaji, cat, row_group, idx, origin, sample, sg_h, sg_k),
        )

    for group in ALL_STUDY_GROUPS:
        cur.execute("INSERT INTO study_groups VALUES (?, ?, ?, ?, ?, ?)", group)

    # Deduplicate by (kanji, reading) while preserving stable_id priority
    seen_keys = set()
    inserted_vocab = 0
    ctx_counts: Dict[str, int] = {}
    pos_counts: Dict[str, int] = {}
    jlpt_counts: Dict[str, int] = {}

    for row in ALL_CURATED_VOCAB + list(extra_vocab):
        sid, kanji, reading, meaning_zh, pos_code, ctx_code, jlpt, pitch, ex_ja, cloze_sub, ex_zh, tip = row
        dedup_key = (kanji or reading, reading)
        if dedup_key in seen_keys:
            continue
        seen_keys.add(dedup_key)

        romaji = kana_to_romaji(reading)
        pos_label = POS_LABELS.get(pos_code, "名词")
        ctx_label = CONTEXT_LABELS.get(ctx_code, "情感与状态")
        conjugations = generate_conjugations(kanji, reading, pos_code)
        cloze = build_cloze(ex_ja, cloze_sub)

        cur.execute(
            "INSERT INTO vocab_entries VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
            (
                sid, kanji, reading, romaji, meaning_zh,
                pos_code, pos_label, ctx_code, ctx_label,
                jlpt, pitch, conjugations, ex_ja, cloze, ex_zh, tip
            ),
        )
        inserted_vocab += 1
        ctx_counts[ctx_code] = ctx_counts.get(ctx_code, 0) + 1
        pos_counts[pos_code] = pos_counts.get(pos_code, 0) + 1
        jlpt_key = f"N{jlpt}"
        jlpt_counts[jlpt_key] = jlpt_counts.get(jlpt_key, 0) + 1

    conn.commit()
    conn.execute("VACUUM")
    conn.close()

    size_kb = OUT_DB.stat().st_size / 1024.0
    print(f"Generated {OUT_DB} (v{SCHEMA_VERSION}, {size_kb:.1f} KB)")
    print(f"  Kana items   : {len(KANA_ROWS)}")
    print(f"  Study groups : {len(ALL_STUDY_GROUPS)} (18 Contexts + 7 POS)")
    print(f"  Vocab entries: {inserted_vocab}")
    print(f"  By JLPT      : {dict(sorted(jlpt_counts.items(), reverse=True))}")
    print(f"  By POS       : {pos_counts}")
    print(f"  By Context   : {ctx_counts}")


def main() -> None:
    parser = argparse.ArgumentParser(description="Kotoba One-Click Offline Lexicon Builder")
    parser.add_argument("--import-csv", type=Path, default=None, help="Optional UTF-8 CSV file to merge into the DB")
    parser.add_argument("--import-jmdict-json", type=Path, default=None, help="Optional jmdict-simplified JSON file to merge")
    parser.add_argument("--jmdict-limit", type=int, default=1000, help="Max common entries to import from JMdict JSON")
    parser.add_argument("--export-csv-template", type=Path, default=None, help="Write a starter custom CSV template and exit")
    args = parser.parse_args()

    if args.export_csv_template:
        export_csv_template(args.export_csv_template)
        return

    extra: List[Tuple] = []
    if args.import_csv and args.import_csv.exists():
        extra.extend(load_csv_vocab(args.import_csv))
        print(f"Loaded {len(extra)} entries from CSV: {args.import_csv}")
    if args.import_jmdict_json and args.import_jmdict_json.exists():
        jm = load_jmdict_simplified_json(args.import_jmdict_json, limit=args.jmdict_limit)
        extra.extend(jm)
        print(f"Loaded {len(jm)} common entries from JMdict JSON: {args.import_jmdict_json}")

    build_db(extra)


if __name__ == "__main__":
    main()
