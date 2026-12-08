# Custom LoRA / QLoRA Model Training

1. Install training dependencies on a CUDA GPU machine: `pip install -r training/requirements.txt`
2. Validate and split JSONL dataset:
   ```bash
   python training/scripts/prepare_dataset.py --input training/datasets/sample_bilingual_dataset.jsonl
   ```
3. Launch QLoRA fine-tuning:
   ```bash
   python training/scripts/train_qlora.py --config training/configs/qlora_qwen2_5_7b.yaml
   ```
4. Merge and export adapter:
   ```bash
   python training/exports/export_lora_and_gguf.py --base-model Qwen/Qwen2.5-7B-Instruct --adapter-dir training/checkpoints/lt-ai-qwen2.5-7b-lora-v1 --export-dir training/exports/lt-ai-qwen2.5-7b-v1
   ```
