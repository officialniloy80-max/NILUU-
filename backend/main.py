"""
Niloy Aviator Analyzer - Python FastAPI Backend
Provides authenticated REST endpoints and real-time WebSocket streaming
for validated public historical Aviator round telemetry.
"""

import os
import math
import time
from typing import List, Optional, Set
from fastapi import FastAPI, WebSocket, WebSocketDisconnect, Header, HTTPException, Query
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, Field, field_validator

API_TOKEN = os.getenv("NILOY_API_TOKEN", "")

app = FastAPI(
    title="Niloy Aviator Analyzer API",
    version="1.0.0",
    description="Historical round telemetry ingestion & analytics API. Does not predict future outcomes."
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["GET", "POST"],
    allow_headers=["*"],
)


class RoundPayload(BaseModel):
    round_id: str = Field(..., min_length=1, max_length=64)
    multiplier: float = Field(..., ge=1.0, le=1_000_000.0)
    timestamp_ms: int = Field(default_factory=lambda: int(time.time() * 1000))
    source: str = Field(default="REST_API")

    @field_validator("multiplier")
    @classmethod
    def check_finite(cls, v: float) -> float:
        if math.isnan(v) or math.isinf(v):
            raise ValueError("multiplier must be finite")
        return round(v, 2)


# In-memory ring buffer (replace with PostgreSQL/SQLite for multi-worker persistence)
ROUNDS_STORE: List[RoundPayload] = []
ROUND_IDS: Set[str] = set()


class ConnectionManager:
    def __init__(self) -> None:
        self.active: List[WebSocket] = []

    async def connect(self, ws: WebSocket) -> None:
        await ws.accept()
        self.active.append(ws)

    def disconnect(self, ws: WebSocket) -> None:
        if ws in self.active:
            self.active.remove(ws)

    async def broadcast_round(self, payload: RoundPayload) -> None:
        dead: List[WebSocket] = []
        data = payload.model_dump()
        for ws in self.active:
            try:
                await ws.send_json(data)
            except Exception:
                dead.append(ws)
        for ws in dead:
            self.disconnect(ws)


manager = ConnectionManager()


def verify_token(authorization: Optional[str], x_api_key: Optional[str]) -> None:
    if not API_TOKEN:
        return
    bearer = ""
    if authorization and authorization.lower().startswith("bearer "):
        bearer = authorization[7:].strip()
    if bearer != API_TOKEN and (x_api_key or "").strip() != API_TOKEN:
        raise HTTPException(status_code=401, detail="Invalid or missing API token")


@app.get("/api/v1/health")
async def health(
    authorization: Optional[str] = Header(default=None),
    x_api_key: Optional[str] = Header(default=None),
):
    verify_token(authorization, x_api_key)
    return {
        "status": "ok",
        "service": "niloy-aviator-fastapi",
        "version": "1.0.0",
        "rounds_stored": len(ROUNDS_STORE),
    }


@app.get("/api/v1/rounds")
async def list_rounds(
    limit: int = Query(default=100, ge=1, le=1000),
    authorization: Optional[str] = Header(default=None),
    x_api_key: Optional[str] = Header(default=None),
):
    verify_token(authorization, x_api_key)
    recent = list(reversed(ROUNDS_STORE[-limit:]))
    return {"rounds": [r.model_dump() for r in recent], "count": len(recent)}


@app.post("/api/v1/rounds")
async def submit_round(
    payload: RoundPayload,
    authorization: Optional[str] = Header(default=None),
    x_api_key: Optional[str] = Header(default=None),
):
    verify_token(authorization, x_api_key)
    if payload.round_id in ROUND_IDS:
        raise HTTPException(status_code=409, detail="Duplicate round_id")
    ROUNDS_STORE.append(payload)
    ROUND_IDS.add(payload.round_id)
    if len(ROUNDS_STORE) > 5000:
        removed = ROUNDS_STORE.pop(0)
        ROUND_IDS.discard(removed.round_id)

    await manager.broadcast_round(payload)
    return payload.model_dump()


@app.websocket("/ws/live")
async def ws_live(websocket: WebSocket):
    if API_TOKEN:
        auth = websocket.headers.get("authorization", "")
        api_key = websocket.headers.get("x-api-key", "")
        bearer = auth[7:].strip() if auth.lower().startswith("bearer ") else ""
        if bearer != API_TOKEN and api_key.strip() != API_TOKEN:
            await websocket.close(code=1008)
            return

    await manager.connect(websocket)
    try:
        if ROUNDS_STORE:
            await websocket.send_json({
                "rounds": [r.model_dump() for r in reversed(ROUNDS_STORE[-30:])],
                "count": min(len(ROUNDS_STORE), 30),
            })
        while True:
            msg = await websocket.receive_text()
            if "ping" in msg:
                await websocket.send_json({"type": "pong"})
    except WebSocketDisconnect:
        manager.disconnect(websocket)
