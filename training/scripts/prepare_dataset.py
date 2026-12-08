"""Dataset validation, cleaning, deduplication, and deterministic train/val split for LT AI."""
import argparse
import hashlib
import json
import random
from pathlib import Path
from typing import List, Tuple

ALLOWED_CATEGORIES = {
    "Bengali", "English", "Mathematics", "Physics", "Chemistry", "Biology",
    "Programming", "Computer Science", "General Knowledge", "Reasoning",
    "Educational content", "Conversation", "Responsible AI",
}


def validate_and_clean_jsonl(input_path: Path) -> Tuple[List[dict], List[str]]:
    errors: List[str] = []
    seen_hashes = set()
    cleaned: List[dict] = []

    with input_path.open("r", encoding="utf-8") as f:
        for line_no, raw_line in enumerate(f, start=1):
            line = raw_line.strip()
            if not line:
                continue
            try:
                row = json.loads(line)
            except json.JSONDecodeError as exc:
                errors.append(f"Line {line_no}: invalid JSON ({exc})")
                continue

            msgs = row.get("messages")
            if not isinstance(msgs, list) or len(msgs) < 2:
                errors.append(f"Line {line_no}: 'messages' must contain at least 2 turns")
                continue

            if row.get("category") not in ALLOWED_CATEGORIES:
                errors.append(f"Line {line_no}: unknown category '{row.get('category')}'")
                continue

            if not row.get("license"):
                errors.append(f"Line {line_no}: missing 'license' provenance field")
                continue

            canonical = json.dumps(msgs, ensure_ascii=False, sort_keys=True)
            digest = hashlib.sha256(canonical.encode("utf-8")).hexdigest()
            if digest in seen_hashes:
                continue
            seen_hashes.add(digest)
            cleaned.append(row)

    return cleaned, errors


def split_dataset(rows: List[dict], val_ratio: float = 0.1, seed: int = 42) -> Tuple[List[dict], List[dict]]:
    shuffled = list(rows)
    random.Random(seed).shuffle(shuffled)
    if len(shuffled) <= 1:
        return shuffled, []
    val_count = max(1, int(len(shuffled) * val_ratio))
    return shuffled[val_count:], shuffled[:val_count]


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--input", required=True)
    parser.add_argument("--out-dir", default="training/datasets/processed")
    parser.add_argument("--val-ratio", type=float, default=0.1)
    parser.add_argument("--seed", type=int, default=42)
    args = parser.parse_args()

    rows, errs = validate_and_clean_jsonl(Path(args.input))
    if errs:
        raise ValueError("Dataset validation failed:\n" + "\n".join(errs))

    train_rows, val_rows = split_dataset(rows, val_ratio=args.val_ratio, seed=args.seed)
    out = Path(args.out_dir)
    out.mkdir(parents=True, exist_ok=True)
    for name, subset in [("train.jsonl", train_rows), ("val.jsonl", val_rows)]:
        with (out / name).open("w", encoding="utf-8") as fp:
            for item in subset:
                fp.write(json.dumps(item, ensure_ascii=False) + "\n")
    print(f"Prepared {len(train_rows)} train and {len(val_rows)} val records in {out}")


if __name__ == "__main__":
    main()
