-- StaySphere database: 5 tables. Each statement ends with a semicolon.

CREATE TABLE IF NOT EXISTS users (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    username   TEXT NOT NULL UNIQUE,
    password   TEXT NOT NULL,
    name       TEXT NOT NULL,
    role       TEXT NOT NULL,
    department TEXT
);

CREATE TABLE IF NOT EXISTS rooms (
    id     INTEGER PRIMARY KEY AUTOINCREMENT,
    number TEXT NOT NULL UNIQUE,
    type   TEXT NOT NULL,
    floor  INTEGER NOT NULL,
    price  REAL NOT NULL,
    status TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS reservations (
    id        INTEGER PRIMARY KEY AUTOINCREMENT,
    guest_id  INTEGER NOT NULL REFERENCES users(id),
    room_id   INTEGER NOT NULL REFERENCES rooms(id),
    check_in  TEXT NOT NULL,
    check_out TEXT NOT NULL,
    active    INTEGER NOT NULL DEFAULT 1,
    total     REAL NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS requests (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    type         TEXT NOT NULL,
    guest_id     INTEGER NOT NULL DEFAULT 0,
    room_id      INTEGER NOT NULL REFERENCES rooms(id),
    description  TEXT NOT NULL,
    priority     TEXT NOT NULL,
    status       TEXT NOT NULL,
    staff_id     INTEGER NOT NULL DEFAULT 0,
    submitted_at TEXT NOT NULL,
    turnover     INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS notifications (
    id      INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER NOT NULL REFERENCES users(id),
    message TEXT NOT NULL,
    is_read INTEGER NOT NULL DEFAULT 0
);
