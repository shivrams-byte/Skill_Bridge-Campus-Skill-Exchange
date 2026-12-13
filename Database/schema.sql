-- ============================================================================
-- SkillBridge - Intelligent Campus Skill Exchange & Peer Learning Platform
-- SQLite Database Schema (Normalized, Foreign Keys & Integrity Constraints)
-- ============================================================================

PRAGMA foreign_keys = ON;

-- ----------------------------------------------------------------------------
-- 1. USERS: Registered college students (act as both learners and mentors)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    full_name       TEXT    NOT NULL CHECK (length(trim(full_name)) >= 2),
    email           TEXT    NOT NULL UNIQUE COLLATE NOCASE,
    usn             TEXT    UNIQUE COLLATE NOCASE CHECK (usn IS NULL OR length(trim(usn)) >= 4),
    department      TEXT    NOT NULL CHECK (length(trim(department)) >= 2),
    semester        INTEGER NOT NULL CHECK (semester BETWEEN 1 AND 8),
    bio             TEXT    NOT NULL DEFAULT '',
    password_hash   TEXT    NOT NULL CHECK (length(password_hash) >= 20),
    created_at      TEXT    NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%SZ', 'now'))
);

-- ----------------------------------------------------------------------------
-- 2. SKILLS: Canonical catalog of campus skills across 7 approved categories
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS skills (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    name            TEXT    NOT NULL UNIQUE COLLATE NOCASE CHECK (length(trim(name)) >= 2),
    category        TEXT    NOT NULL CHECK (
                        category IN (
                            'Programming',
                            'AI/ML',
                            'Web Development',
                            'UI/UX Design',
                            'Communication',
                            'Mathematics',
                            'Others'
                        )
                    ),
    description     TEXT    NOT NULL DEFAULT ''
);

-- ----------------------------------------------------------------------------
-- 3. USER_SKILLS: Skills a student can TEACH or wants to LEARN
--    Unique(user_id, skill_id, direction) prevents duplicate listings
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS user_skills (
    id                INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id           INTEGER NOT NULL,
    skill_id          INTEGER NOT NULL,
    direction         TEXT    NOT NULL CHECK (direction IN ('TEACH', 'LEARN')),
    proficiency       TEXT    NOT NULL CHECK (proficiency IN ('BEGINNER', 'INTERMEDIATE', 'ADVANCED')),
    experience_notes  TEXT    NOT NULL DEFAULT '',
    created_at        TEXT    NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%SZ', 'now')),
    FOREIGN KEY (user_id)  REFERENCES users(id)  ON DELETE CASCADE,
    FOREIGN KEY (skill_id) REFERENCES skills(id) ON DELETE CASCADE,
    UNIQUE (user_id, skill_id, direction)
);

-- ----------------------------------------------------------------------------
-- 4. AVAILABILITY: Weekly mentor/learner free time slots
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS availability (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id         INTEGER NOT NULL,
    day_of_week     TEXT    NOT NULL CHECK (day_of_week IN ('MON', 'TUE', 'WED', 'THU', 'FRI', 'SAT', 'SUN')),
    start_time      TEXT    NOT NULL CHECK (start_time GLOB '[0-2][0-9]:[0-5][0-9]'),
    end_time        TEXT    NOT NULL CHECK (end_time GLOB '[0-2][0-9]:[0-5][0-9]' AND end_time > start_time),
    preferred_mode  TEXT    NOT NULL DEFAULT 'BOTH' CHECK (preferred_mode IN ('ONLINE', 'IN_PERSON', 'BOTH')),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    UNIQUE (user_id, day_of_week, start_time, end_time)
);

-- ----------------------------------------------------------------------------
-- 5. MATCH_REQUESTS: Peer learning requests sent from learner to mentor
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS match_requests (
    id                INTEGER PRIMARY KEY AUTOINCREMENT,
    requester_id      INTEGER NOT NULL,
    mentor_id         INTEGER NOT NULL,
    skill_id          INTEGER NOT NULL,
    proposed_time     TEXT    NOT NULL CHECK (length(trim(proposed_time)) >= 5),
    duration_minutes  INTEGER NOT NULL CHECK (duration_minutes BETWEEN 15 AND 180),
    mode              TEXT    NOT NULL CHECK (mode IN ('ONLINE', 'IN_PERSON')),
    note              TEXT    NOT NULL DEFAULT '',
    status            TEXT    NOT NULL DEFAULT 'PENDING'
                              CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED', 'CANCELLED')),
    created_at        TEXT    NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%SZ', 'now')),
    updated_at        TEXT    NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%SZ', 'now')),
    FOREIGN KEY (requester_id) REFERENCES users(id)  ON DELETE CASCADE,
    FOREIGN KEY (mentor_id)    REFERENCES users(id)  ON DELETE CASCADE,
    FOREIGN KEY (skill_id)     REFERENCES skills(id) ON DELETE CASCADE,
    CHECK (requester_id != mentor_id)
);

-- ----------------------------------------------------------------------------
-- 6. SESSIONS: Scheduled and completed peer learning sessions
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sessions (
    id                 INTEGER PRIMARY KEY AUTOINCREMENT,
    request_id         INTEGER UNIQUE,
    learner_id         INTEGER NOT NULL,
    mentor_id          INTEGER NOT NULL,
    skill_id           INTEGER NOT NULL,
    scheduled_at       TEXT    NOT NULL CHECK (length(trim(scheduled_at)) >= 5),
    duration_minutes   INTEGER NOT NULL CHECK (duration_minutes BETWEEN 15 AND 180),
    mode               TEXT    NOT NULL CHECK (mode IN ('ONLINE', 'IN_PERSON')),
    location_or_link   TEXT    NOT NULL DEFAULT '',
    status             TEXT    NOT NULL DEFAULT 'SCHEDULED'
                               CHECK (status IN ('SCHEDULED', 'COMPLETED', 'CANCELLED')),
    learner_confirmed  INTEGER NOT NULL DEFAULT 0 CHECK (learner_confirmed IN (0, 1)),
    mentor_confirmed   INTEGER NOT NULL DEFAULT 0 CHECK (mentor_confirmed IN (0, 1)),
    credit_settled     INTEGER NOT NULL DEFAULT 0 CHECK (credit_settled IN (0, 1)),
    created_at         TEXT    NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%SZ', 'now')),
    completed_at       TEXT,
    FOREIGN KEY (request_id) REFERENCES match_requests(id) ON DELETE SET NULL,
    FOREIGN KEY (learner_id) REFERENCES users(id)          ON DELETE CASCADE,
    FOREIGN KEY (mentor_id)  REFERENCES users(id)          ON DELETE CASCADE,
    FOREIGN KEY (skill_id)   REFERENCES skills(id)         ON DELETE CASCADE,
    CHECK (learner_id != mentor_id),
    CHECK (NOT (status = 'CANCELLED' AND credit_settled = 1))
);

-- ----------------------------------------------------------------------------
-- 7. CREDIT_WALLETS: Skill Minutes balance per student (starter balance = 60)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS credit_wallets (
    user_id       INTEGER PRIMARY KEY,
    balance       INTEGER NOT NULL DEFAULT 60 CHECK (balance >= 0),
    total_earned  INTEGER NOT NULL DEFAULT 0  CHECK (total_earned >= 0),
    total_spent   INTEGER NOT NULL DEFAULT 0  CHECK (total_spent >= 0),
    updated_at    TEXT    NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%SZ', 'now')),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- ----------------------------------------------------------------------------
-- 8. CREDIT_TRANSACTIONS: Immutable audit ledger with unique event_key
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS credit_transactions (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id        INTEGER NOT NULL,
    session_id     INTEGER,
    event_key      TEXT    NOT NULL UNIQUE,
    tx_type        TEXT    NOT NULL CHECK (tx_type IN ('STARTER_BONUS', 'EARN', 'SPEND')),
    amount         INTEGER NOT NULL CHECK (amount > 0),
    balance_after  INTEGER NOT NULL CHECK (balance_after >= 0),
    description    TEXT    NOT NULL,
    created_at     TEXT    NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%SZ', 'now')),
    FOREIGN KEY (user_id)    REFERENCES users(id)    ON DELETE CASCADE,
    FOREIGN KEY (session_id) REFERENCES sessions(id) ON DELETE SET NULL
);

-- Prevent duplicate credit settlement per session and transaction direction
CREATE UNIQUE INDEX IF NOT EXISTS idx_tx_unique_session_type
    ON credit_transactions(session_id, tx_type)
    WHERE session_id IS NOT NULL;

-- Database-level guard: a cancelled session must never receive credit transactions
CREATE TRIGGER IF NOT EXISTS trg_prevent_credit_on_cancelled_session
BEFORE INSERT ON credit_transactions
WHEN NEW.session_id IS NOT NULL
BEGIN
    SELECT RAISE(ABORT, 'Cancelled session cannot transfer credits')
    WHERE EXISTS (
        SELECT 1 FROM sessions
        WHERE id = NEW.session_id AND status = 'CANCELLED'
    );
END;

-- ----------------------------------------------------------------------------
-- 9. REVIEWS: Post-session ratings (once per participant per session)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS reviews (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    session_id   INTEGER NOT NULL,
    reviewer_id  INTEGER NOT NULL,
    reviewee_id  INTEGER NOT NULL,
    rating       INTEGER NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment      TEXT    NOT NULL DEFAULT '',
    created_at   TEXT    NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%SZ', 'now')),
    FOREIGN KEY (session_id)  REFERENCES sessions(id) ON DELETE CASCADE,
    FOREIGN KEY (reviewer_id) REFERENCES users(id)    ON DELETE CASCADE,
    FOREIGN KEY (reviewee_id) REFERENCES users(id)    ON DELETE CASCADE,
    CHECK (reviewer_id != reviewee_id),
    UNIQUE (session_id, reviewer_id)
);

-- ----------------------------------------------------------------------------
-- 10. AUTH_TOKENS: SHA-256 hashed bearer tokens with expiry and revocation
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS auth_tokens (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id     INTEGER NOT NULL,
    token_hash  TEXT    NOT NULL UNIQUE,
    expires_at  TEXT    NOT NULL,
    revoked     INTEGER NOT NULL DEFAULT 0 CHECK (revoked IN (0, 1)),
    created_at  TEXT    NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%SZ', 'now')),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- ----------------------------------------------------------------------------
-- PERFORMANCE INDEXES
-- ----------------------------------------------------------------------------
CREATE INDEX IF NOT EXISTS idx_user_skills_user      ON user_skills(user_id, direction);
CREATE INDEX IF NOT EXISTS idx_user_skills_skill     ON user_skills(skill_id, direction);
CREATE INDEX IF NOT EXISTS idx_availability_user     ON availability(user_id, day_of_week);
CREATE INDEX IF NOT EXISTS idx_requests_mentor       ON match_requests(mentor_id, status);
CREATE INDEX IF NOT EXISTS idx_requests_requester    ON match_requests(requester_id, status);
CREATE INDEX IF NOT EXISTS idx_sessions_learner      ON sessions(learner_id, status);
CREATE INDEX IF NOT EXISTS idx_sessions_mentor       ON sessions(mentor_id, status);
CREATE INDEX IF NOT EXISTS idx_tx_user_created       ON credit_transactions(user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_reviews_reviewee      ON reviews(reviewee_id);
CREATE INDEX IF NOT EXISTS idx_auth_tokens_user      ON auth_tokens(user_id, revoked);
