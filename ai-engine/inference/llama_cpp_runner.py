"""llama.cpp GGUF quantized inference launcher for CPU/GPU self-hosting."""
import subprocess
from pathlib import Path


def launch_llama_cpp_server(
    gguf_model_path: str,
    port: int = 8001,
    ctx_size: int = 8192,
    n_gpu_layers: int = -1,
) -> subprocess.Popen:
    path = Path(gguf_model_path)
    if not path.exists():
        raise FileNotFoundError(f"GGUF model file not found: {gguf_model_path}")
    cmd = [
        "llama-server",
        "-m", str(path),
        "--port", str(port),
        "-c", str(ctx_size),
        "-ngl", str(n_gpu_layers),
    ]
    return subprocess.Popen(cmd)
