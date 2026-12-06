"""
Secure FLACTIS Backend Proxy for:
1. Hugging Face Bucket Speech-to-Text:
   Bucket: tahaahmad4667/personal-speech-to-text-model-bucket
   Architecture: Wav2Vec2ForCTC (fine-tuned from facebook/wav2vec2-large-robust-ft-swbd-300h)
2. Optional Fish Audio TTS proxy (keeps FISH_API_KEY off the Android APK)

Usage:
  pip install -r requirements.txt
  export HF_TOKEN=...          # optional for public bucket, required for private buckets
  export FISH_API_KEY=...      # optional, for Fish Audio TTS proxy
  uvicorn hf_stt_server:app --host 0.0.0.0 --port 8080
"""

import io
import os
import time
import urllib.request
from pathlib import Path
from typing import Optional

import soundfile as sf
import torch
from fastapi import FastAPI, File, Form, HTTPException, UploadFile
from fastapi.responses import Response
from pydantic import BaseModel
from transformers import Wav2Vec2ForCTC, Wav2Vec2Processor

BUCKET_ID = "tahaahmad4667/personal-speech-to-text-model-bucket"
MODEL_CACHE_DIR = Path(os.getenv("FLACTIS_MODEL_DIR", "./model_cache/wav2vec2_personal"))
BUCKET_FILES = [
    "config.json",
    "preprocessor_config.json",
    "pytorch_model.bin",
    "special_tokens_map.json",
    "tokenizer_config.json",
    "vocab.json",
]

app = FastAPI(title="FLACTIS Secure Voice Backend", version="1.0.0")

_processor: Optional[Wav2Vec2Processor] = None
_model: Optional[Wav2Vec2ForCTC] = None


def ensure_bucket_downloaded() -> Path:
    MODEL_CACHE_DIR.mkdir(parents=True, exist_ok=True)
    hf_token = os.getenv("HF_TOKEN", "").strip()
    for fname in BUCKET_FILES:
        dest = MODEL_CACHE_DIR / fname
        if dest.exists() and dest.stat().st_size > 0:
            continue
        url = f"https://huggingface.co/buckets/{BUCKET_ID}/resolve/{fname}"
        req = urllib.request.Request(url)
        if hf_token:
            req.add_header("Authorization", f"Bearer {hf_token}")
        with urllib.request.urlopen(req, timeout=300) as resp, open(dest, "wb") as out:
            while chunk := resp.read(1024 * 1024):
                out.write(chunk)
    return MODEL_CACHE_DIR


def get_model():
    global _processor, _model
    if _processor is None or _model is None:
        model_dir = ensure_bucket_downloaded()
        _processor = Wav2Vec2Processor.from_pretrained(str(model_dir))
        _model = Wav2Vec2ForCTC.from_pretrained(str(model_dir))
        _model.eval()
    return _processor, _model


@app.get("/health")
def health():
    fish_key = (os.getenv("FISH_API_KEY") or os.getenv("FISH_AUDIO_API_KEY") or "").strip()
    return {
        "status": "ok",
        "bucket": BUCKET_ID,
        "architecture": "Wav2Vec2ForCTC",
        "supported_output_script": "English A-Z CTC (32 tokens)",
        "fish_audio_configured": bool(fish_key),
    }


@app.post("/v1/stt/transcribe")
async def transcribe_audio(
    audio: UploadFile = File(...),
    language: str = Form("en"),
):
    start = time.time()
    raw_bytes = await audio.read()
    if not raw_bytes:
        raise HTTPException(status_code=400, detail="Empty audio payload")

    data, sample_rate = sf.read(io.BytesIO(raw_bytes), dtype="float32")
    if data.ndim > 1:
        data = data.mean(axis=1)
    if sample_rate != 16000:
        raise HTTPException(
            status_code=400,
            detail=f"Expected 16000 Hz WAV audio, got {sample_rate} Hz",
        )

    processor, model = get_model()
    inputs = processor(data, sampling_rate=16000, return_tensors="pt", padding=True)
    with torch.no_grad():
        logits = model(inputs.input_values).logits
    predicted_ids = torch.argmax(logits, dim=-1)
    transcript = processor.batch_decode(predicted_ids)[0].strip()

    latency_ms = int((time.time() - start) * 1000)
    return {
        "text": transcript.lower().capitalize() if transcript else "",
        "raw_ctc": transcript,
        "language": "en",
        "bucket": BUCKET_ID,
        "latency_ms": latency_ms,
    }


class FishTtsPayload(BaseModel):
    text: str
    reference_id: Optional[str] = None
    model: str = "s3-pro"
    speed: float = 1.0


@app.post("/v1/tts/fish")
async def fish_audio_proxy(payload: FishTtsPayload):
    api_key = (os.getenv("FISH_API_KEY") or os.getenv("FISH_AUDIO_API_KEY") or "").strip()
    if not api_key:
        raise HTTPException(status_code=503, detail="FISH_API_KEY / FISH_AUDIO_API_KEY not configured on backend server")

    import json

    ref_id = (payload.reference_id or os.getenv("FISH_AUDIO_VOICE_ID") or "").strip()
    body = {
        "text": payload.text,
        "format": "mp3",
        "prosody": {"speed": payload.speed},
    }
    if ref_id:
        body["reference_id"] = ref_id

    req = urllib.request.Request(
        "https://api.fish.audio/v1/tts",
        data=json.dumps(body).encode("utf-8"),
        method="POST",
        headers={
            "Authorization": f"Bearer {api_key}",
            "Content-Type": "application/json",
            "model": payload.model,
        },
    )
    with urllib.request.urlopen(req, timeout=30) as resp:
        audio_bytes = resp.read()
    return Response(content=audio_bytes, media_type="audio/mpeg")
