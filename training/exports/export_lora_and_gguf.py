"""Merge LoRA adapter weights and register exported model metadata."""
import argparse
import json
from pathlib import Path


def export_merged_model(base_model: str, adapter_dir: str, export_dir: str, version: str):
    from peft import PeftModel
    from transformers import AutoModelForCausalLM, AutoTokenizer

    out = Path(export_dir)
    out.mkdir(parents=True, exist_ok=True)
    base = AutoModelForCausalLM.from_pretrained(base_model, device_map="auto")
    merged = PeftModel.from_pretrained(base, adapter_dir).merge_and_unload()
    merged.save_pretrained(out)
    AutoTokenizer.from_pretrained(adapter_dir).save_pretrained(out)

    manifest = {
        "model_id": f"lt-ai-{version}",
        "base_model": base_model,
        "adapter_source": adapter_dir,
        "version": version,
        "format": "safetensors",
    }
    (out / "lt_ai_version_manifest.json").write_text(json.dumps(manifest, indent=2), encoding="utf-8")
    print(f"Exported merged model and version manifest to {out}")


if __name__ == "__main__":
    p = argparse.ArgumentParser()
    p.add_argument("--base-model", required=True)
    p.add_argument("--adapter-dir", required=True)
    p.add_argument("--export-dir", required=True)
    p.add_argument("--version", default="1.0.0-lora")
    args = p.parse_args()
    export_merged_model(args.base_model, args.adapter_dir, args.export_dir, args.version)
