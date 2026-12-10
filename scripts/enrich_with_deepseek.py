#!/usr/bin/env python3
"""
Kotoba v4 DeepSeek Batch Vocabulary Enrichment Script
-----------------------------------------------------
Enriches pending (or failed) entries in kotoba_content_v4.db using DeepSeek via AsyncOpenAI:
  - Reads DEEPSEEK_API_KEY from environment
  - Uses static SYSTEM_PROMPT (rules + 18-scene whitelist + Few-shot) for context cache hits
  - Enforces response_format={"type": "json_object"} and temperature=0.3
  - Strictly validates every item before SQLite commit:
      * exact card_id match
      * scene_group in 18-scene whitelist
      * non-empty required fields
      * cloze_target in example_jp (no model-drawn blanks) -> programmatically builds example_cloze
  - Per-item validation failure marks enrich_status='failed' without blocking valid items in the batch
  - Resumable via enrich_status ('pending' / 'failed' -> 'enriched')

Example trial run (20 N5 words):
  set DEEPSEEK_API_KEY=sk-xxxx
  python scripts/enrich_with_deepseek.py --level N5 --limit 20 --concurrency 5 --batch-size 10
"""

import argparse
import asyncio
import json
import os
import sqlite3
import sys
import time
from pathlib import Path
from typing import Any, Dict, List, Optional, Tuple

from openai import AsyncOpenAI

ROOT = Path(__file__).resolve().parent.parent
DEFAULT_DB = ROOT / "app" / "src" / "main" / "assets" / "databases" / "kotoba_content_v4.db"

# Exact 18 Context Groups matching study_groups (dimension='CONTEXT') in kotoba_content_v4.db
SCENE_WHITELIST: Dict[str, str] = {
    "konbini": "便利店点单",
    "train": "电车通勤",
    "food": "日常饮食",
    "daily": "校园与学习",
    "weather": "时间与天气",
    "home": "居家与生活",
    "travel": "旅行与问路",
    "emotion": "情感与状态",
    "shopping": "购物与穿搭",
    "work": "职场与办公",
    "health": "身体与医院",
    "social": "社交与人际",
    "society": "社会与新闻",
    "mindset": "思维与观点",
    "nature_sci": "自然与科技",
    "nuance_n3": "进阶副词与拟态",
    "business_keigo": "商务敬语与职场高阶",
    "literature_n1": "书面文学与高阶辨析",
}

# Static, immutable system prompt designed to maximize DeepSeek context cache hits
SYSTEM_PROMPT = """你是一位精通 JLPT（N5–N1）教学法、东京声调与日语词源的资深词典编纂专家。
你的任务是为批量输入的日语词汇生成精炼准确的中文释义、唯一场景分组、自然日语例句、句中目标词活用形、例句中文翻译及记忆提示。

### 严格输出格式（必须输出合法 JSON 对象）
返回一个 JSON 对象，顶层键固定为 `"items"`，值为数组。数组中的每一项必须包含且仅包含以下 7 个非空字符串字段：
- `"card_id"`: 原样回传输入中的 `card_id`（严禁篡改、遗漏或增删）。
- `"meaning_zh"`: 精炼准确的简体中文核心释义（多义用顿号「、」隔开，不超过 24 字）。
- `"scene_group"`: 必须严格从下方【18 个场景分组白名单】中选择最贴切的英文 code，禁止发明新 code。
- `"example_jp"`: 1 句自然、地道、难度与该词 JLPT 等级匹配的完整日语例句（10–28 字，严禁包含任何下划线 `___` 挖空符号）。
- `"cloze_target"`: `example_jp` 中**实际出现的目标词原形或活用形子串**（必须满足 `cloze_target in example_jp`，脚本将据此程序化生成完形填空；严禁包含下划线）。
- `"example_zh"`: `example_jp` 对应的自然简体中文翻译。
- `"memory_tip"`: 1 句高价值记忆提示（优先点出汉字词根联想、自他动词/反义词配对、固定搭配或易混辨析，15–45 字）。

### 18 个场景分组白名单（scene_group 只能取以下 key）
- `konbini`: 便利店点单（买单、袋子、便当、价格、商品）
- `train`: 电车通勤（车站、换乘、交通工具、道路步行）
- `food`: 日常饮食（点菜、食材、口味、餐具、做饭）
- `daily`: 校园与学习（上课、考试、读书、语言、学校）
- `weather`: 时间与天气（四季、晴雨冷暖、时间日期、天文）
- `home`: 居家与生活（房间、家电、清扫、起居日常动作）
- `travel`: 旅行与问路（酒店、机场、方向、观光、特产）
- `emotion`: 情感与状态（喜怒哀乐、心情感受、常见基础状态）
- `shopping`: 购物与穿搭（衣物鞋帽、尺码颜色、试穿、外貌形容）
- `work`: 职场与办公（公司、会议、日程、邮件、一般工作事务）
- `health`: 身体与医院（身体部位、病症就医、运动、饮食起居健康）
- `social`: 社交与人际（家人朋友、寒暄礼仪、邀约协助、授受关系）
- `society`: 社会与新闻（政治法律、经济制度、公共环境、媒体文化）
- `mindset`: 思维与观点（判断比较、思考逻辑、性格态度、抽象认知）
- `nature_sci`: 自然与科技（自然地理、动植物、数理实验、IT与机械）
- `nuance_n3`: 进阶副词与拟态（拟声拟态词、程度副词、语感微差副词）
- `business_keigo`: 商务敬语与职场高阶（N2–N1 敬语、商业决策、正式公文与项目推进）
- `literature_n1`: 书面文学与高阶辨析（N2–N1 报刊社论、书面成语、四字熟语与文学表达）

### Few-shot 示例
输入：
```json
{
  "words": [
    {"card_id": "v_tanos_n4_0001", "kanji": "温める", "reading": "あたためる", "pos": "V1", "jlpt": "N4", "meaning_en": "to warm, to heat"},
    {"card_id": "v_tanos_n1_0001", "kanji": "払拭する", "reading": "ふっしょくする", "pos": "VS", "jlpt": "N1", "meaning_en": "to wipe out, to dispel"}
  ]
}
```
输出：
```json
{
  "items": [
    {
      "card_id": "v_tanos_n4_0001",
      "meaning_zh": "加热、温热",
      "scene_group": "konbini",
      "example_jp": "コンビニでお弁当を温めてもらいました。",
      "cloze_target": "温めて",
      "example_zh": "在便利店请店员帮忙把便当加热了。",
      "memory_tip": "他动词（人加热食物），对应自动词为「温まる（变暖）」；便利店高频用语。"
    },
    {
      "card_id": "v_tanos_n1_0001",
      "meaning_zh": "拭去、彻底消除（疑虑或偏见）",
      "scene_group": "literature_n1",
      "example_jp": "丁寧な説明によって利用者の不安を払拭しました。",
      "cloze_target": "払拭",
      "example_zh": "通过细致说明彻底消除了用户的顾虑。",
      "memory_tip": "N1 报刊高频词，常构成固定搭配「不安を払拭する / 偏見を払拭する」。"
    }
  ]
}
```
"""


def validate_enriched_item(
    raw: Any,
    expected_card_id: str,
) -> Tuple[Optional[Dict[str, str]], Optional[str]]:
    """
    Strictly validates a single enriched item returned by the LLM.
    Returns (validated_dict, None) on success or (None, error_reason) on failure.
    """
    if not isinstance(raw, dict):
        return None, "item_not_dict"

    card_id = str(raw.get("card_id", "")).strip()
    if card_id != expected_card_id:
        return None, f"card_id_mismatch(got={card_id})"

    required_fields = (
        "meaning_zh",
        "scene_group",
        "example_jp",
        "cloze_target",
        "example_zh",
        "memory_tip",
    )
    cleaned: Dict[str, str] = {"card_id": card_id}
    for field in required_fields:
        val = raw.get(field)
        if not isinstance(val, str) or not val.strip():
            return None, f"empty_field:{field}"
        cleaned[field] = val.strip()

    scene = cleaned["scene_group"]
    if scene not in SCENE_WHITELIST:
        return None, f"invalid_scene_group:{scene}"

    example_jp = cleaned["example_jp"]
    cloze_target = cleaned["cloze_target"]
    if "___" in example_jp or "＿" in example_jp:
        return None, "model_wrote_underscores_in_example_jp"
    if "___" in cloze_target or "＿" in cloze_target:
        return None, "model_wrote_underscores_in_cloze_target"
    if cloze_target not in example_jp:
        return None, f"cloze_target_not_in_example_jp({cloze_target})"

    # Programmatically construct example_cloze (never trust model blanks)
    cleaned["example_cloze"] = example_jp.replace(cloze_target, "______", 1)
    cleaned["context_label"] = SCENE_WHITELIST[scene]
    return cleaned, None


def fetch_target_rows(
    db_path: Path,
    level: Optional[int],
    retry_failed: bool,
    limit: Optional[int],
) -> List[Dict[str, Any]]:
    status_filter = "failed" if retry_failed else "pending"
    conn = sqlite3.connect(str(db_path))
    conn.row_factory = sqlite3.Row
    sql = """
        SELECT stable_id, kanji, reading, pos_code, jlpt_level, meaning_en
        FROM vocab_entries
        WHERE enrich_status = ?
    """
    params: List[Any] = [status_filter]
    if level is not None:
        sql += " AND jlpt_level = ?"
        params.append(level)
    sql += " ORDER BY jlpt_level DESC, stable_id ASC"
    if limit is not None and limit > 0:
        sql += " LIMIT ?"
        params.append(limit)

    rows = [dict(r) for r in conn.execute(sql, params).fetchall()]
    conn.close()
    return rows


def persist_batch_results(
    db_path: Path,
    succeeded: List[Dict[str, str]],
    failed: List[Tuple[str, str]],
) -> None:
    conn = sqlite3.connect(str(db_path), timeout=30.0)
    cur = conn.cursor()
    for item in succeeded:
        cur.execute(
            """
            UPDATE vocab_entries
            SET meaning_zh = ?,
                context_code = ?,
                context_label = ?,
                example_ja = ?,
                example_cloze = ?,
                example_zh = ?,
                memory_tip = ?,
                enrich_status = 'enriched',
                enrich_error = ''
            WHERE stable_id = ?
            """,
            (
                item["meaning_zh"],
                item["scene_group"],
                item["context_label"],
                item["example_jp"],
                item["example_cloze"],
                item["example_zh"],
                item["memory_tip"],
                item["card_id"],
            ),
        )
    for card_id, err in failed:
        cur.execute(
            """
            UPDATE vocab_entries
            SET enrich_status = 'failed',
                enrich_error = ?
            WHERE stable_id = ?
            """,
            (err[:240], card_id),
        )
    conn.commit()
    conn.close()


async def process_batch(
    client: AsyncOpenAI,
    model: str,
    batch_idx: int,
    total_batches: int,
    batch_rows: List[Dict[str, Any]],
    sem: asyncio.Semaphore,
    db_lock: asyncio.Lock,
    db_path: Path,
) -> Tuple[int, int, int, int]:
    """
    Returns (ok_count, fail_count, cache_hit_tokens, prompt_tokens).
    """
    payload = {
        "words": [
            {
                "card_id": r["stable_id"],
                "kanji": r["kanji"] or r["reading"],
                "reading": r["reading"],
                "pos": r["pos_code"],
                "jlpt": f"N{r['jlpt_level']}",
                "meaning_en": r["meaning_en"],
            }
            for r in batch_rows
        ]
    }
    user_prompt = json.dumps(payload, ensure_ascii=False)
    expected_ids = [r["stable_id"] for r in batch_rows]

    async with sem:
        raw_content: Optional[str] = None
        cache_hits = 0
        prompt_tokens = 0
        last_api_err = ""

        for attempt in range(1, 4):
            try:
                resp = await client.chat.completions.create(
                    model=model,
                    messages=[
                        {"role": "system", "content": SYSTEM_PROMPT},
                        {"role": "user", "content": user_prompt},
                    ],
                    response_format={"type": "json_object"},
                    temperature=0.3,
                    max_tokens=6144,
                )
                raw_content = resp.choices[0].message.content or ""
                if resp.usage:
                    prompt_tokens = resp.usage.prompt_tokens or 0
                    details = getattr(resp.usage, "prompt_tokens_details", None)
                    if details is not None:
                        cache_hits = getattr(details, "cached_tokens", 0) or 0
                    elif hasattr(resp.usage, "prompt_cache_hit_tokens"):
                        cache_hits = getattr(resp.usage, "prompt_cache_hit_tokens", 0) or 0
                break
            except Exception as e:
                last_api_err = str(e)
                wait_sec = attempt * 2.0
                print(f"[Batch {batch_idx}/{total_batches}] API error (attempt {attempt}/3): {e}; retrying in {wait_sec:.0f}s")
                await asyncio.sleep(wait_sec)

        succeeded: List[Dict[str, str]] = []
        failed: List[Tuple[str, str]] = []

        if raw_content is None:
            failed = [(cid, f"api_error:{last_api_err}") for cid in expected_ids]
        else:
            try:
                parsed = json.loads(raw_content)
                items_list = parsed.get("items")
                if not isinstance(items_list, list):
                    raise ValueError("top-level 'items' is not a list")
                by_id: Dict[str, Any] = {}
                for obj in items_list:
                    if isinstance(obj, dict) and "card_id" in obj:
                        by_id[str(obj["card_id"]).strip()] = obj

                for cid in expected_ids:
                    if cid not in by_id:
                        failed.append((cid, "missing_in_model_output"))
                        continue
                    valid, err = validate_enriched_item(by_id[cid], cid)
                    if valid is not None:
                        succeeded.append(valid)
                    else:
                        failed.append((cid, err or "unknown_validation_error"))
            except Exception as parse_err:
                failed = [(cid, f"json_parse_error:{parse_err}") for cid in expected_ids]

        async with db_lock:
            persist_batch_results(db_path, succeeded, failed)

        cache_note = f"cache_hit={cache_hits}/{prompt_tokens}" if prompt_tokens else ""
        print(
            f"[Batch {batch_idx}/{total_batches}] ok={len(succeeded)} fail={len(failed)} {cache_note}"
        )
        if failed:
            for cid, reason in failed[:3]:
                print(f"    -> FAILED {cid}: {reason}")
        return len(succeeded), len(failed), cache_hits, prompt_tokens


def parse_level_arg(level_str: Optional[str]) -> Optional[int]:
    if not level_str:
        return None
    mapping = {"N5": 5, "N4": 4, "N3": 3, "N2": 2, "N1": 1}
    key = level_str.strip().upper()
    if key not in mapping:
        raise argparse.ArgumentTypeError("level must be one of N5, N4, N3, N2, N1")
    return mapping[key]


async def async_main(args: argparse.Namespace) -> None:
    api_key = os.environ.get("DEEPSEEK_API_KEY", "").strip()
    if not api_key:
        print("ERROR: Environment variable DEEPSEEK_API_KEY is not set.", file=sys.stderr)
        sys.exit(1)

    db_path = Path(args.db).resolve()
    if not db_path.exists():
        print(f"ERROR: Database not found: {db_path}", file=sys.stderr)
        sys.exit(1)

    rows = fetch_target_rows(
        db_path=db_path,
        level=args.level,
        retry_failed=args.retry_failed,
        limit=args.limit,
    )
    if not rows:
        mode_str = "failed" if args.retry_failed else "pending"
        lvl_str = f"N{args.level}" if args.level else "ALL"
        print(f"No '{mode_str}' rows found for level={lvl_str}. Nothing to do.")
        return

    batches = [rows[i:i + args.batch_size] for i in range(0, len(rows), args.batch_size)]
    print(
        f"Starting DeepSeek enrichment: rows={len(rows)}, batches={len(batches)}, "
        f"batch_size={args.batch_size}, concurrency={args.concurrency}, model={args.model}"
    )

    client = AsyncOpenAI(api_key=api_key, base_url=args.base_url)
    sem = asyncio.Semaphore(args.concurrency)
    db_lock = asyncio.Lock()

    t0 = time.perf_counter()
    results = []
    # Prime DeepSeek prefix cache with batch 1 before launching concurrent batches
    first_res = await process_batch(client, args.model, 1, len(batches), batches[0], sem, db_lock, db_path)
    results.append(first_res)
    if len(batches) > 1:
        tasks = [
            process_batch(client, args.model, idx + 2, len(batches), batch, sem, db_lock, db_path)
            for idx, batch in enumerate(batches[1:])
        ]
        results.extend(await asyncio.gather(*tasks))
    await client.close()

    total_ok = sum(r[0] for r in results)
    total_fail = sum(r[1] for r in results)
    total_cache_hit = sum(r[2] for r in results)
    total_prompt = sum(r[3] for r in results)
    elapsed = time.perf_counter() - t0

    print("\n=== DeepSeek Enrichment Complete ===")
    print(f"Elapsed      : {elapsed:.1f}s")
    print(f"Enriched OK  : {total_ok}")
    print(f"Failed       : {total_fail} (re-run with --retry-failed to retry)")
    if total_prompt > 0:
        print(f"Prompt Cache : {total_cache_hit}/{total_prompt} tokens ({total_cache_hit * 100.0 / total_prompt:.1f}% hit)")


def main() -> None:
    parser = argparse.ArgumentParser(description="Batch enrich Kotoba v4 SQLite vocabulary with DeepSeek")
    parser.add_argument("--level", type=parse_level_arg, default=None, help="Filter by JLPT level: N5|N4|N3|N2|N1")
    parser.add_argument("--limit", type=int, default=None, help="Maximum number of rows to enrich in this run")
    parser.add_argument("--concurrency", type=int, default=10, help="Concurrent API requests (default: 10)")
    parser.add_argument("--batch-size", type=int, default=20, help="Words per request (default: 20)")
    parser.add_argument("--retry-failed", action="store_true", help="Retry rows marked enrich_status='failed'")
    parser.add_argument("--db", type=str, default=str(DEFAULT_DB), help="Path to kotoba_content_v4.db")
    parser.add_argument("--base-url", type=str, default="https://api.deepseek.com", help="OpenAI-compatible base URL")
    parser.add_argument("--model", type=str, default="deepseek-chat", help="Model name (default: deepseek-chat)")
    args = parser.parse_args()

    asyncio.run(async_main(args))


if __name__ == "__main__":
    main()
