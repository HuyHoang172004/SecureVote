import os
import secrets
import sqlite3
from contextlib import asynccontextmanager, closing
from datetime import datetime, timezone
from pathlib import Path
from typing import Literal
from uuid import UUID, uuid4

from fastapi import FastAPI, HTTPException, Request
from pydantic import BaseModel, Field


class StartRequest(BaseModel):
    card_id_hex: str = Field(min_length=16, max_length=16, pattern=r"^[0-9A-F]{16}$")
    applet_version: str = Field(pattern=r"^[0-9]{1,3}\.[0-9]{1,3}\.[0-9]{1,3}$")


class CompleteRequest(BaseModel):
    session_id: UUID
    echo_hex: str = Field(min_length=64, max_length=64, pattern=r"^[0-9A-F]{64}$")
    sw: Literal["9000"]


class StartResponse(BaseModel):
    session_id: UUID
    challenge_hex: str
    status: Literal["PENDING"] = "PENDING"


class CompleteResponse(BaseModel):
    session_id: UUID
    status: Literal["TRANSPORT_OK"] = "TRANSPORT_OK"


@asynccontextmanager
async def lifespan(app: FastAPI):
    app.state.db_path = Path(
        os.environ.get("SECUREVOTE_DB_PATH", Path(__file__).with_name("transport.sqlite3"))
    ).resolve()
    schema = Path(__file__).with_name("001_dev_transport_sessions.sql").read_text(encoding="utf-8")
    with closing(sqlite3.connect(app.state.db_path, timeout=5)) as connection:
        connection.executescript(schema)
    yield


app = FastAPI(title="SecureVote Foundation Backend", lifespan=lifespan)


@app.get("/health")
def health():
    return {"status": "ok"}


@app.post("/api/v1/dev/transport/start", status_code=201)
def start_transport(payload: StartRequest, request: Request) -> StartResponse:
    session = StartResponse(session_id=uuid4(), challenge_hex=secrets.token_hex(32).upper())
    with closing(sqlite3.connect(request.app.state.db_path, timeout=5)) as connection, connection:
        connection.execute(
            """
            INSERT INTO dev_transport_sessions
                (session_id, card_id_hex, applet_version, challenge_hex, status, created_at)
            VALUES (?, ?, ?, ?, ?, ?)
            """,
            (
                str(session.session_id), payload.card_id_hex, payload.applet_version,
                session.challenge_hex, session.status, datetime.now(timezone.utc).isoformat(),
            ),
        )
    return session


@app.post("/api/v1/dev/transport/complete")
def complete_transport(payload: CompleteRequest, request: Request) -> CompleteResponse:
    session_id = str(payload.session_id)
    with closing(sqlite3.connect(request.app.state.db_path, timeout=5)) as connection, connection:
        # The conditional update lets only one completion consume the pending session.
        updated = connection.execute(
            """
            UPDATE dev_transport_sessions
            SET echo_hex = ?, status = 'TRANSPORT_OK', completed_at = ?
            WHERE session_id = ? AND status = 'PENDING' AND challenge_hex = ?
            """,
            (payload.echo_hex, datetime.now(timezone.utc).isoformat(), session_id, payload.echo_hex),
        )
        if updated.rowcount == 0:
            row = connection.execute(
                "SELECT status FROM dev_transport_sessions WHERE session_id = ?", (session_id,)
            ).fetchone()
            if row is None:
                raise HTTPException(status_code=404, detail="Session not found")
            if row[0] == "TRANSPORT_OK":
                raise HTTPException(status_code=409, detail="Session already completed")
            raise HTTPException(status_code=422, detail="Echo does not match challenge")
    return CompleteResponse(session_id=payload.session_id)
