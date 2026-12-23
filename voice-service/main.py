import base64
import os
import time
from collections import defaultdict, deque

import requests
from flask import Flask, jsonify, request

app = Flask(__name__)
GEMINI_API_KEY = os.environ.get("GEMINI_API_KEY", "")
MIRA_ACCESS_TOKEN = os.environ.get("MIRA_ACCESS_TOKEN", "")
MODEL_ID = "gemini-3.8-flash-tts"
VOICE_NAME = "Tavi"

# Basic per-instance guardrail. Configure Cloud Run max instances and API quotas too.
_recent = defaultdict(deque)
MAX_CHARS = 1200
MAX_REQUESTS_PER_MINUTE = 12

@app.get("/health")
def health():
    return jsonify({"ok": True, "voice": VOICE_NAME, "model": MODEL_ID})

@app.post("/speak")
def speak():
    if not GEMINI_API_KEY:
        return jsonify({"error": "Server speech API key is not configured"}), 503
    if MIRA_ACCESS_TOKEN and request.headers.get("Authorization") != f"Bearer {MIRA_ACCESS_TOKEN}":
        return jsonify({"error": "Unauthorized"}), 401

    now = time.time()
    client = request.headers.get("X-Forwarded-For", request.remote_addr or "unknown").split(",")[0]
    q = _recent[client]
    while q and now - q[0] > 60:
        q.popleft()
    if len(q) >= MAX_REQUESTS_PER_MINUTE:
        return jsonify({"error": "Rate limit reached; try again shortly"}), 429
    q.append(now)

    payload = request.get_json(silent=True) or {}
    text = str(payload.get("text", "")).strip()
    if not text:
        return jsonify({"error": "Text is required"}), 400
    if len(text) > MAX_CHARS:
        return jsonify({"error": f"Text exceeds {MAX_CHARS} characters"}), 413

    url = f"https://generativelanguage.googleapis.com/v1beta/models/{MODEL_ID}:generateContent?key={GEMINI_API_KEY}"
    body = {
        "contents": [{
            "role": "user",
            "parts": [{"text": text, "speechMetadata": {"style": "friendly, warm, natural conversational delivery"}}]
        }],
        "generationConfig": {
            "responseModalities": ["AUDIO"],
            "speechConfig": {"voiceConfig": {"voice": VOICE_NAME}}
        }
    }
    try:
        response = requests.post(url, json=body, timeout=80)
        if response.status_code >= 400:
            return jsonify({"error": "Google speech request failed", "details": response.text[:1200]}), 502
        data = response.json()
        parts = data["candidates"][0]["content"]["parts"]
        audio = next(p["inlineData"]["data"] for p in parts if "inlineData" in p)
        return jsonify({"audioBase64": audio, "mimeType": "audio/wav", "voice": VOICE_NAME})
    except (requests.RequestException, KeyError, IndexError, StopIteration, ValueError) as exc:
        app.logger.exception("TTS request failed")
        return jsonify({"error": "Speech generation failed", "details": str(exc)[:500]}), 502

if __name__ == "__main__":
    app.run(host="0.0.0.0", port=int(os.environ.get("PORT", "8080")))
