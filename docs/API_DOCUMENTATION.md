# SkillBridge REST API Documentation

**Base URL (Tomcat ROOT deployment)**: `http://localhost:8080`  
**Android Emulator Base URL**: `http://10.0.2.2:8080`  
**Content-Type**: `application/json; charset=UTF-8`

All responses share a uniform generic envelope (`ApiResponse<T>`):

```json
{
  "success": true,
  "message": "Human-readable status message",
  "data": { ... },
  "errorCode": null,
  "timestamp": "2026-12-13T04:58:49.115110Z"
}
```

Protected routes require the header:
`Authorization: Bearer <token>`

---

## 1. Health & Authentication

### `GET /api/health` *(Public)*
Returns backend availability, registered student count, and background worker sync status.

### `POST /api/auth/register` *(Public)*
Registers a new student, hashes password with salted PBKDF2-SHA256, grants 60 starter Skill Minutes, and returns `{ token, user, wallet }`.
- **Body**:
```json
{
  "fullName": "Nikhil Joshi",
  "email": "nikhil@campus.edu",
  "usn": "1DS24CS999",
  "department": "CSE",
  "semester": 4,
  "password": "Campus@123",
  "bio": "Android developer"
}
```
- **Responses**: `201 Created`, `400 VALIDATION_ERROR`, `409 CONFLICT` (duplicate email or USN).

### `POST /api/auth/login` *(Public)*
Authenticates email + password and returns `{ token, user, wallet }`.
- **Responses**: `200 OK`, `401 UNAUTHORIZED`.

### `POST /api/auth/logout` *(Auth Required)*
Revokes the current SHA-256 hashed bearer token immediately in `auth_tokens`.

---

## 2. Student Profile & Weekly Availability

### `GET /api/users/{id}` *(Auth Required)*
Returns `{ user, skills, availability, reviews, reminders }`.

### `PUT /api/users/{id}` *(Auth Required — self only)*
Updates `fullName`, `usn`, `department`, `semester` (`1..8`), and `bio`. Returns `403 FORBIDDEN` if `{id}` does not match the authenticated user.

### `GET /api/users/{id}/availability` *(Auth Required)*
Lists student's weekly availability slots.

### `POST /api/users/{id}/availability` *(Auth Required — self only)*
Adds a weekly slot (`dayOfWeek`: `MON..SUN`, `startTime`: `HH:mm`, `endTime`: `HH:mm`, `preferredMode`: `ONLINE|IN_PERSON|BOTH`).

### `DELETE /api/users/{id}/availability/{slotId}` *(Auth Required — self only)*
Deletes an availability slot.

---

## 3. Skills Catalog & Student Skill Listings

### `GET /api/skills` *(Public)*
Optional query params: `?category=Programming&q=Java`.

### `POST /api/skills` *(Auth Required)*
Creates a new catalog skill across the 7 valid categories (`Programming`, `AI/ML`, `Web Development`, `UI/UX Design`, `Communication`, `Mathematics`, `Others`).

### `GET /api/user-skills/{userId}` *(Auth Required)*
Lists all `TEACH` and `LEARN` skills for `{userId}`.

### `POST /api/user-skills` *(Auth Required)*
Adds a `TEACH` or `LEARN` skill listing (`skillId` or `skillName` + `category`, `direction`, `proficiency`: `BEGINNER|INTERMEDIATE|ADVANCED`, `experienceNotes`). Rejects duplicates `(user_id, skill_id, direction)` with `409 INVALID_SKILL`.

### `PUT /api/user-skills/{id}` *(Auth Required — owner only)*
Updates proficiency and experience notes.

### `DELETE /api/user-skills/{id}` *(Auth Required — owner only)*
Removes a student's skill listing.

---

## 4. Smart Rule-Based Mentor Matching

### `GET /api/matches` *(Auth Required)*
Query params:
- `q`: keyword search (skill name or category)
- `skillId`: exact skill filter
- `category`: category filter (`All` or any of the 7 categories)
- `proficiency`: `ADVANCED`, `INTERMEDIATE`, `BEGINNER`, or `All`
- `strategy`: `weighted` *(default 50/20/20/10)* or `availability` *(schedule-first 40/15/35/10)*

Returns sorted `MatchRecommendation[]` with `matchScore` (`0–100`), component scores (`skillRelevanceScore`, `levelCompatibilityScore`, `availabilityOverlapScore`, `mentorRatingScore`), and `reasons[]`. Never includes the requesting student themselves.

---

## 5. Learning Requests & Session Lifecycle

### `GET /api/requests` *(Auth Required)*
Optional `?type=incoming|outgoing`.

### `POST /api/requests` *(Auth Required)*
Body: `{ mentorId, skillId, proposedTime, durationMinutes (15..180), mode (ONLINE|IN_PERSON), note }`.
Rejects self-requests and validates that the mentor teaches `skillId`.

### `PUT /api/requests/{id}` *(Auth Required)*
Body: `{ action: "ACCEPT" | "REJECT" | "CANCEL", scheduledAt?, locationOrLink? }`.
- `ACCEPT` *(mentor only)* atomically marks the request `ACCEPTED` and creates a `SCHEDULED` session.
- `REJECT` *(mentor only)* marks `REJECTED`.
- `CANCEL` *(requester only)* marks `CANCELLED`.

### `GET /api/sessions` *(Auth Required)*
Optional `?status=SCHEDULED|COMPLETED|CANCELLED|ALL`.

### `POST /api/sessions` *(Auth Required)*
Directly schedules a session between participant students (`learnerId`, `mentorId`, `skillId`, `scheduledAt`, `durationMinutes`, `mode`, `locationOrLink`).

### `POST /api/sessions/{id}/confirm` *(Auth Required — participant only)*
Marks caller's completion confirmation. When both learner and mentor have confirmed, atomically debits learner, credits mentor, writes unique-key ledger transactions, and sets session status to `COMPLETED`. Rejects duplicate confirmations (`409 INVALID_SESSION`), cancelled sessions (`409 INVALID_SESSION`), and insufficient learner balance (`409 INSUFFICIENT_CREDITS`) with full rollback.

### `POST /api/sessions/{id}/cancel` *(Auth Required — participant only)*
Cancels a `SCHEDULED` session; never transfers credits.

### `POST /api/sessions/{id}/review` *(Auth Required — participant only)*
Submits `{ rating (1..5), comment }` for a `COMPLETED` session. Allowed once per participant per session (`409 CONFLICT` on duplicate).

---

## 6. Skill Wallet & Digital Skill Passport

### `GET /api/wallet/{userId}` *(Auth Required — self only)*
Returns `{ userId, balance, totalEarned, totalSpent, updatedAt, transactions[] }`.

### `GET /api/analytics/{userId}` *(Auth Required)*
Returns the student's `SkillPassport` including teaching/learning totals, average rating, category activity breakdown, earned/locked achievement badges, top campus mentors, and popular campus skills.
