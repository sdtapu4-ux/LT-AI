"""Evaluate LT AI checkpoints on bilingual Bengali & English benchmarks."""
import json
from pathlib import Path


def compute_exact_and_token_f1(prediction: str, reference: str) -> dict:
    pred_tokens = prediction.lower().split()
    ref_tokens = reference.lower().split()
    if not pred_tokens or not ref_tokens:
        return {"exact": 0.0, "token_f1": 0.0}
    common = set(pred_tokens) & set(ref_tokens)
    if not common:
        return {"exact": 0.0, "token_f1": 0.0}
    prec = len(common) / len(pred_tokens)
    rec = len(common) / len(ref_tokens)
    f1 = 2 * prec * rec / (prec + rec)
    return {"exact": float(prediction.strip() == reference.strip()), "token_f1": round(f1, 4)}


def evaluate_predictions_file(pred_jsonl: Path) -> dict:
    scores = []
    for line in pred_jsonl.read_text(encoding="utf-8").splitlines():
        if not line.strip():
            continue
        row = json.loads(line)
        scores.append(compute_exact_and_token_f1(row["prediction"], row["reference"]))
    avg_f1 = round(sum(s["token_f1"] for s in scores) / max(1, len(scores)), 4)
    return {"samples": len(scores), "avg_token_f1": avg_f1}
