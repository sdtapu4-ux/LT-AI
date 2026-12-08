from pathlib import Path
import sys

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from scripts.prepare_dataset import split_dataset, validate_and_clean_jsonl  # noqa: E402
from evaluation.eval_checkpoints import compute_exact_and_token_f1  # noqa: E402


def test_sample_dataset_validates_and_splits():
    sample = Path(__file__).resolve().parents[1] / "datasets" / "sample_bilingual_dataset.jsonl"
    rows, errs = validate_and_clean_jsonl(sample)
    assert errs == []
    assert len(rows) == 5
    train, val = split_dataset(rows, val_ratio=0.2, seed=42)
    assert len(train) + len(val) == 5


def test_eval_f1_metric():
    score = compute_exact_and_token_f1("LT AI supports Bengali", "LT AI supports Bengali")
    assert score["exact"] == 1.0
    assert score["token_f1"] == 1.0
