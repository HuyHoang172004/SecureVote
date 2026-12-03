CREATE TABLE IF NOT EXISTS dev_transport_sessions (
    session_id TEXT PRIMARY KEY NOT NULL,
    card_id_hex TEXT NOT NULL,
    applet_version TEXT NOT NULL,
    challenge_hex TEXT NOT NULL,
    echo_hex TEXT,
    status TEXT NOT NULL CHECK (status IN ('PENDING', 'TRANSPORT_OK')),
    created_at TEXT NOT NULL,
    completed_at TEXT
);
