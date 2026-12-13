# SkillBridge Database Design (`Database/schema.sql`)

Engine: **SQLite 3** (`skillbridge.db`) with `PRAGMA foreign_keys = ON`, WAL journal mode, prepared statements, and database-level check/unique/trigger constraints.

---

## Entity-Relationship Overview

```text
users (1) ──────── (N) user_skills (N) ──────── (1) skills
  │                                                   │
  ├── (1:N) availability                              │
  ├── (1:1) credit_wallets                            │
  ├── (1:N) credit_transactions ◄───────┐             │
  ├── (1:N) auth_tokens                 │             │
  ├── (1:N) match_requests ─────────────┼─────────────┤
  └── (1:N) sessions ───────────────────┘             │
               │                                      │
               └── (1:N) reviews                      │
```

---

## Table Specifications & Integrity Rules

1. **`users`**: `id` (PK), `full_name`, `email` (`UNIQUE COLLATE NOCASE`), `usn` (`UNIQUE COLLATE NOCASE`, nullable, `>= 4` chars when present), `department`, `semester` (`CHECK 1..8`), `bio`, `password_hash` (salted PBKDF2-SHA256), `created_at`.
2. **`skills`**: `id` (PK), `name` (`UNIQUE COLLATE NOCASE`), `category` (`CHECK` across 7 approved categories), `description`.
3. **`user_skills`**: `id` (PK), `user_id` (FK -> `users.id`), `skill_id` (FK -> `skills.id`), `direction` (`TEACH|LEARN`), `proficiency` (`BEGINNER|INTERMEDIATE|ADVANCED`), `experience_notes`, `UNIQUE(user_id, skill_id, direction)` preventing duplicate listings.
4. **`availability`**: `id` (PK), `user_id` (FK), `day_of_week` (`MON..SUN`), `start_time`, `end_time` (`CHECK end_time > start_time`), `preferred_mode` (`ONLINE|IN_PERSON|BOTH`), `UNIQUE(user_id, day_of_week, start_time, end_time)`.
5. **`match_requests`**: `id` (PK), `requester_id` (FK), `mentor_id` (FK), `skill_id` (FK), `proposed_time`, `duration_minutes` (`CHECK 15..180`), `mode` (`ONLINE|IN_PERSON`), `note`, `status` (`PENDING|ACCEPTED|REJECTED|CANCELLED`), `CHECK(requester_id != mentor_id)`.
6. **`sessions`**: `id` (PK), `request_id` (`UNIQUE` FK -> `match_requests.id`), `learner_id` (FK), `mentor_id` (FK), `skill_id` (FK), `scheduled_at`, `duration_minutes` (`CHECK 15..180`), `mode`, `location_or_link`, `status` (`SCHEDULED|COMPLETED|CANCELLED`), `learner_confirmed` (`0|1`), `mentor_confirmed` (`0|1`), `credit_settled` (`0|1`), `completed_at`, `CHECK(learner_id != mentor_id)`, `CHECK(NOT (status = 'CANCELLED' AND credit_settled = 1))`.
7. **`credit_wallets`**: `user_id` (PK & FK -> `users.id`), `balance` (default `60`, `CHECK balance >= 0`), `total_earned` (`CHECK >= 0`), `total_spent` (`CHECK >= 0`), `updated_at`.
8. **`credit_transactions`**: `id` (PK), `user_id` (FK), `session_id` (FK), `event_key` (`UNIQUE`), `tx_type` (`STARTER_BONUS|EARN|SPEND`), `amount` (`CHECK > 0`), `balance_after` (`CHECK >= 0`), `description`, `created_at`.
   - Partial unique index `idx_tx_unique_session_type ON credit_transactions(session_id, tx_type) WHERE session_id IS NOT NULL` prevents settling credits twice for a session.
   - Trigger `trg_prevent_credit_on_cancelled_session` aborts any transaction insertion referencing a `CANCELLED` session.
9. **`reviews`**: `id` (PK), `session_id` (FK), `reviewer_id` (FK), `reviewee_id` (FK), `rating` (`CHECK 1..5`), `comment`, `CHECK(reviewer_id != reviewee_id)`, `UNIQUE(session_id, reviewer_id)`.
10. **`auth_tokens`**: `id` (PK), `user_id` (FK), `token_hash` (`UNIQUE` SHA-256 hex digest), `expires_at`, `revoked` (`0|1`), `created_at`.

---

## Sample Demonstration Accounts (`Database/seed_data.sql`)

All demo accounts share password **`Student@123`** (stored solely as salted PBKDF2-SHA256 hashes):

| Student | Email | USN | Dept & Sem | Teaches | Wants to Learn |
|---|---|---|---|---|---|
| Aarav Sharma | `shivrams@campus.edu` | `1DS24CS001` | CSE Sem 4 | Core Java & OOP, SQL & DB Design | Python Programming, UI/UX Design |
| Diya Nair | `diya@campus.edu` | `1DS24AI014` | AIML Sem 4 | Python Programming, ML Basics | Core Java & OOP |
| Rohan Verma | `rohan@campus.edu` | `1DS24IS022` | ISE Sem 4 | UI/UX Design & Figma, HTML/CSS & REST | Core Java & OOP |
| Meera Kulkarni | `meera@campus.edu` | `1DS24CS035` | CSE Sem 6 | DSA, Discrete Math, Core Java & OOP | Prompt & LLM Engineering |
| Karthik Rao | `karthik@campus.edu` | `1DS24EC019` | ECE Sem 4 | Technical Presentation, Tech Writing | Python Programming |
| Ananya Iyer | `ananya@campus.edu` | `1DS24AI041` | AIML Sem 3 | Git & GitHub, HTML/CSS & REST | Core Java & OOP |
