"""Custom LoRA / QLoRA fine-tuning pipeline for LT AI using Transformers, PEFT, and TRL."""
import argparse
import yaml
from pathlib import Path


def run_training(config_path: str):
    import torch
    from datasets import load_dataset
    from peft import LoraConfig, prepare_model_for_kbit_training
    from transformers import AutoModelForCausalLM, AutoTokenizer, BitsAndBytesConfig, TrainingArguments
    from trl import SFTTrainer

    cfg = yaml.safe_load(Path(config_path).read_text(encoding="utf-8"))
    model_name = cfg["model_name"]
    tokenizer = AutoTokenizer.from_pretrained(model_name, trust_remote_code=False)
    if tokenizer.pad_token is None:
        tokenizer.pad_token = tokenizer.eos_token

    bnb_config = None
    if cfg.get("use_qlora_4bit", True):
        bnb_config = BitsAndBytesConfig(
            load_in_4bit=True,
            bnb_4bit_quant_type="nf4",
            bnb_4bit_compute_dtype=torch.bfloat16,
            bnb_4bit_use_double_quant=True,
        )

    model = AutoModelForCausalLM.from_pretrained(
        model_name,
        quantization_config=bnb_config,
        device_map="auto",
        trust_remote_code=False,
    )
    if bnb_config is not None:
        model = prepare_model_for_kbit_training(model)

    lora_cfg = LoraConfig(
        r=cfg["lora"]["r"],
        lora_alpha=cfg["lora"]["lora_alpha"],
        lora_dropout=cfg["lora"]["lora_dropout"],
        target_modules=cfg["lora"]["target_modules"],
        bias="none",
        task_type="CAUSAL_LM",
    )

    dataset = load_dataset("json", data_files=cfg["dataset_path"], split="train")

    def format_chat(example):
        return {"text": tokenizer.apply_chat_template(example["messages"], tokenize=False)}

    dataset = dataset.map(format_chat)
    split = dataset.train_test_split(test_size=cfg.get("val_ratio", 0.1), seed=cfg.get("seed", 42))

    train_args = TrainingArguments(
        output_dir=cfg["adapter_output_dir"],
        num_train_epochs=cfg["training"]["num_train_epochs"],
        per_device_train_batch_size=cfg["training"]["per_device_train_batch_size"],
        gradient_accumulation_steps=cfg["training"]["gradient_accumulation_steps"],
        learning_rate=cfg["training"]["learning_rate"],
        warmup_ratio=cfg["training"]["warmup_ratio"],
        logging_steps=cfg["training"]["logging_steps"],
        save_steps=cfg["training"]["save_steps"],
        bf16=cfg["training"].get("bf16", True) and torch.cuda.is_available(),
        eval_strategy="epoch",
        report_to="none",
    )

    trainer = SFTTrainer(
        model=model,
        tokenizer=tokenizer,
        train_dataset=split["train"],
        eval_dataset=split["test"],
        peft_config=lora_cfg,
        dataset_text_field="text",
        max_seq_length=cfg.get("max_seq_length", 2048),
        args=train_args,
    )
    trainer.train()
    trainer.model.save_pretrained(cfg["adapter_output_dir"])
    tokenizer.save_pretrained(cfg["adapter_output_dir"])
    print(f"Saved LT AI LoRA adapter checkpoint to {cfg['adapter_output_dir']}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--config", default="training/configs/qlora_qwen2_5_7b.yaml")
    args = parser.parse_args()
    run_training(args.config)
