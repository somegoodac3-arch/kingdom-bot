import hashlib
import os
import secrets
import sqlite3
import time
from contextlib import contextmanager
from typing import Any

from fastapi import Depends, FastAPI, Header, HTTPException
from pydantic import BaseModel, Field

DB_PATH = os.getenv("EV_DB_PATH", "ev-anywhere.sqlite3")
ENROLLMENT_CODE = os.getenv("EV_ENROLLMENT_CODE", "")
ADMIN_TOKEN_HASH = hashlib.sha256(os.getenv("EV_ADMIN_TOKEN", "").encode()).hexdigest()
ALLOWED_TASKS = {
    "status_check", "website_check", "collect_diagnostics",
    "check_updates", "open_app", "capture_screen", "stop_automation"
}

app = FastAPI(title="RallyMax E.V. Anywhere API", version="0.1.0")


@contextmanager
def db():
    conn = sqlite3.connect(DB_PATH, timeout=15)
    conn.row_factory = sqlite3.Row
    try:
        conn.execute("PRAGMA journal_mode=WAL")
        conn.execute("PRAGMA foreign_keys=ON")
        yield conn
        conn.commit()
    finally:
        conn.close()


def init_db():
    with db() as conn:
        conn.executescript("""
        CREATE TABLE IF NOT EXISTS devices (
            device_id TEXT PRIMARY KEY,
            name TEXT NOT NULL,
            role TEXT NOT NULL,
            token_hash TEXT NOT NULL,
            last_seen INTEGER NOT NULL DEFAULT 0,
            state TEXT NOT NULL DEFAULT 'offline',
            metadata TEXT NOT NULL DEFAULT '{}'
        );
        CREATE TABLE IF NOT EXISTS reports (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            device_id TEXT NOT NULL,
            kind TEXT NOT NULL,
            body TEXT NOT NULL,
            created_at INTEGER NOT NULL
        );
        CREATE TABLE IF NOT EXISTS tasks (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            target_device TEXT NOT NULL,
            task_type TEXT NOT NULL,
            payload TEXT NOT NULL,
            approved INTEGER NOT NULL,
            status TEXT NOT NULL DEFAULT 'queued',
            created_at INTEGER NOT NULL,
            updated_at INTEGER NOT NULL
        );
        """)


@app.on_event("startup")
def startup():
    init_db()


class RegisterRequest(BaseModel):
    device_id: str = Field(min_length=2, max_length=80, pattern=r"^[a-zA-Z0-9._-]+$")
    name: str = Field(min_length=1, max_length=100)
    role: str = Field(min_length=2, max_length=40)
    enrollment_code: str = Field(min_length=8, max_length=256)


class HeartbeatRequest(BaseModel):
    state: str = Field(default="online", pattern=r"^(online|busy|idle)$")
    metadata: dict[str, Any] = Field(default_factory=dict)


class ReportRequest(BaseModel):
    kind: str = Field(min_length=1, max_length=60)
    body: dict[str, Any] = Field(default_factory=dict)


class TaskRequest(BaseModel):
    target_device: str = Field(min_length=2, max_length=80)
    task_type: str
    payload: dict[str, Any] = Field(default_factory=dict)
    approved: bool = False


def current_device(authorization: str | None = Header(default=None)) -> dict:
    if not authorization or not authorization.startswith("Bearer "):
        raise HTTPException(401, "Missing device token")
    token_hash = hashlib.sha256(authorization[7:].encode()).hexdigest()
    with db() as conn:
        row = conn.execute(
            "SELECT device_id,name,role FROM devices WHERE token_hash=?", (token_hash,)
        ).fetchone()
    if row is None:
        raise HTTPException(401, "Invalid device token")
    return dict(row)


def require_admin(authorization: str | None = Header(default=None)):
    if not os.getenv("EV_ADMIN_TOKEN"):
        raise HTTPException(503, "Server admin token is not configured")
    supplied = authorization[7:] if authorization and authorization.startswith("Bearer ") else ""
    if not secrets.compare_digest(
        hashlib.sha256(supplied.encode()).hexdigest(), ADMIN_TOKEN_HASH
    ):
        raise HTTPException(403, "Admin authorization required")


@app.get("/health")
def health():
    return {"ok": True, "service": "rallymax-ev-anywhere", "time": int(time.time())}


@app.post("/v1/devices/register")
def register_device(req: RegisterRequest):
    if not ENROLLMENT_CODE or not secrets.compare_digest(req.enrollment_code, ENROLLMENT_CODE):
        raise HTTPException(403, "Invalid enrollment code")
    token = secrets.token_urlsafe(32)
    token_hash = hashlib.sha256(token.encode()).hexdigest()
    now = int(time.time())
    with db() as conn:
        conn.execute("""
            INSERT INTO devices(device_id,name,role,token_hash,last_seen,state)
            VALUES(?,?,?,?,?,'online')
            ON CONFLICT(device_id) DO UPDATE SET
              name=excluded.name, role=excluded.role,
              token_hash=excluded.token_hash, last_seen=excluded.last_seen,
              state='online'
        """, (req.device_id, req.name, req.role, token_hash, now))
    return {"device_id": req.device_id, "device_token": token,
            "message": "Save this token securely; it will not be shown again."}


@app.post("/v1/heartbeat")
def heartbeat(req: HeartbeatRequest, device: dict = Depends(current_device)):
    import json
    with db() as conn:
        conn.execute(
            "UPDATE devices SET last_seen=?,state=?,metadata=? WHERE device_id=?",
            (int(time.time()), req.state, json.dumps(req.metadata)[:8000], device["device_id"])
        )
    return {"ok": True, "device_id": device["device_id"]}


@app.get("/v1/devices")
def devices(_: dict = Depends(current_device)):
    now = int(time.time())
    with db() as conn:
        rows = conn.execute(
            "SELECT device_id,name,role,last_seen,state,metadata FROM devices ORDER BY name"
        ).fetchall()
    result = []
    for row in rows:
        item = dict(row)
        item["connection"] = "online" if now - item["last_seen"] <= 90 else "offline"
        result.append(item)
    return {"devices": result}


@app.post("/v1/reports")
def add_report(req: ReportRequest, device: dict = Depends(current_device)):
    import json
    with db() as conn:
        cur = conn.execute(
            "INSERT INTO reports(device_id,kind,body,created_at) VALUES(?,?,?,?)",
            (device["device_id"], req.kind, json.dumps(req.body)[:20000], int(time.time()))
        )
    return {"ok": True, "report_id": cur.lastrowid}


@app.get("/v1/reports")
def list_reports(limit: int = 50, device: dict = Depends(current_device)):
    limit = max(1, min(limit, 100))
    with db() as conn:
        rows = conn.execute(
            "SELECT id,device_id,kind,body,created_at FROM reports ORDER BY id DESC LIMIT ?",
            (limit,)
        ).fetchall()
    return {"reports": [dict(row) for row in rows]}


@app.post("/v1/tasks")
def create_task(req: TaskRequest, _: None = Depends(require_admin)):
    import json
    if req.task_type not in ALLOWED_TASKS:
        raise HTTPException(400, "Task type is not on the server allowlist")
    if not req.approved:
        raise HTTPException(400, "Explicit approval is required before queuing a task")
    now = int(time.time())
    with db() as conn:
        exists = conn.execute(
            "SELECT 1 FROM devices WHERE device_id=?", (req.target_device,)
        ).fetchone()
        if not exists:
            raise HTTPException(404, "Target device is not registered")
        cur = conn.execute("""
            INSERT INTO tasks(target_device,task_type,payload,approved,status,created_at,updated_at)
            VALUES(?,?,?,?, 'queued',?,?)
        """, (req.target_device, req.task_type, json.dumps(req.payload)[:8000], 1, now, now))
    return {"ok": True, "task_id": cur.lastrowid, "status": "queued"}


@app.get("/v1/tasks")
def get_tasks(device: dict = Depends(current_device)):
    with db() as conn:
        rows = conn.execute("""
            SELECT id,task_type,payload,created_at FROM tasks
            WHERE target_device=? AND status='queued' AND approved=1
            ORDER BY id LIMIT 20
        """, (device["device_id"],)).fetchall()
        ids = [row["id"] for row in rows]
        if ids:
            conn.executemany(
                "UPDATE tasks SET status='delivered',updated_at=? WHERE id=?",
                [(int(time.time()), task_id) for task_id in ids]
            )
    return {"tasks": [dict(row) for row in rows]}


@app.post("/v1/tasks/{task_id}/result")
def task_result(task_id: int, result: dict[str, Any], device: dict = Depends(current_device)):
    import json
    with db() as conn:
        cur = conn.execute("""
            UPDATE tasks SET status='completed',payload=?,updated_at=?
            WHERE id=? AND target_device=? AND status='delivered'
        """, (json.dumps({"result": result})[:8000], int(time.time()),
              task_id, device["device_id"]))
        if cur.rowcount == 0:
            raise HTTPException(404, "Task not found or not assigned to this device")
    return {"ok": True}


@app.get("/v1/updates")
def update_manifest(device: dict = Depends(current_device)):
    return {
        "channel": "stable",
        "app": "RallyMax E.V.",
        "minimum_supported_android": 9,
        "device": device["device_id"],
        "note": "Update metadata endpoint is active; signed APK distribution is not configured yet."
    }
