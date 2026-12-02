# Niloy Aviator Analyzer - Python FastAPI Backend

This service provides the secure REST API and WebSocket feed consumed by the Android application.

## Quick Start

```bash
cd backend
python3 -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
export NILOY_API_TOKEN="your-secret-token"
uvicorn main:app --host 0.0.0.0 --port 8000
```

- Android Emulator REST Base URL: `http://10.0.2.2:8000`
- Android Emulator WebSocket URL: `ws://10.0.2.2:8000/ws/live`
- Production deployment should terminate TLS (`https://` and `wss://`) behind Nginx/Caddy/Cloud Run.
