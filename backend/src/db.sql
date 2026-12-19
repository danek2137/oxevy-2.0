-- D1 schema for oxevy-backend.
-- Apply with: npx wrangler d1 execute oxevybundle-backend-db --local --file=src/db.sql

CREATE TABLE IF NOT EXISTS users (
  uuid TEXT PRIMARY KEY,
  name TEXT,
  created_at INTEGER
);

CREATE TABLE IF NOT EXISTS friends (
  a_uuid TEXT,
  b_uuid TEXT,
  status TEXT,
  created_at INTEGER,
  PRIMARY KEY (a_uuid, b_uuid)
);

CREATE TABLE IF NOT EXISTS groups (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  name TEXT,
  owner_uuid TEXT,
  created_at INTEGER
);

CREATE TABLE IF NOT EXISTS group_members (
  group_id INTEGER,
  uuid TEXT,
  PRIMARY KEY (group_id, uuid)
);

CREATE TABLE IF NOT EXISTS messages (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  group_id INTEGER,
  sender_uuid TEXT,
  content TEXT,
  created_at INTEGER,
  session_invite_id INTEGER,
  session_invite_status TEXT
);

CREATE TABLE IF NOT EXISTS party_invites (
  id TEXT PRIMARY KEY,
  party_id TEXT,
  sender TEXT,
  recipient TEXT,
  status TEXT,
  created_at INTEGER,
  expires_at INTEGER
);

CREATE TABLE IF NOT EXISTS cosmetics (
  id TEXT PRIMARY KEY,
  name TEXT,
  slot TEXT,
  rarity TEXT,
  price INTEGER,
  asset TEXT,
  metadata TEXT
);

CREATE TABLE IF NOT EXISTS purchases (
  uuid TEXT,
  cosmetic_id TEXT,
  created_at INTEGER,
  PRIMARY KEY (uuid, cosmetic_id)
);

CREATE TABLE IF NOT EXISTS equipped (
  uuid TEXT,
  slot TEXT,
  cosmetic_id TEXT,
  PRIMARY KEY (uuid, slot)
);

CREATE TABLE IF NOT EXISTS sessions (
  id TEXT PRIMARY KEY,
  host_uuid TEXT,
  world TEXT,
  created_at INTEGER,
  expires_at INTEGER
);

CREATE TABLE IF NOT EXISTS session_invites (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  session_id TEXT,
  recipient TEXT,
  status TEXT
);

-- Lookups used by social, chat, party and session routes.
CREATE INDEX IF NOT EXISTS idx_friends_a ON friends (a_uuid, status);
CREATE INDEX IF NOT EXISTS idx_friends_b ON friends (b_uuid, status);
CREATE INDEX IF NOT EXISTS idx_group_members_uuid ON group_members (uuid, group_id);
CREATE INDEX IF NOT EXISTS idx_messages_group ON messages (group_id, id);
CREATE INDEX IF NOT EXISTS idx_party_invites_recipient ON party_invites (recipient, status);
CREATE INDEX IF NOT EXISTS idx_party_invites_sender ON party_invites (sender, status);
CREATE INDEX IF NOT EXISTS idx_sessions_host ON sessions (host_uuid);
CREATE INDEX IF NOT EXISTS idx_session_invites_recipient ON session_invites (recipient, status);
CREATE INDEX IF NOT EXISTS idx_session_invites_session ON session_invites (session_id);
