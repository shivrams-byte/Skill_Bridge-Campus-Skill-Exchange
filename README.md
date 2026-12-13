# SkillBridge – Intelligent Campus Skill Exchange and Peer Learning Platform

**SkillBridge** is a complete Java-based peer-to-peer campus skill exchange mobile platform built for **OOPs with Java Programming (`1BAIL306`)**, demonstrating Java Labs 1–12 across a native Android (Java + XML) client, a Java 21 Jakarta Servlet backend on Apache Tomcat 10.1+, and a SQLite JDBC database.

---

## Key Features

- **Student Authentication & Profile**: Registration, email/USN validation, salted PBKDF2 password hashing, SHA-256 hashed bearer tokens with expiry & revocation on logout, profile editing, and weekly availability management.
- **Skill Management**: Add, edit, and delete `TEACH` and `LEARN` listings across 7 categories (`Programming`, `AI/ML`, `Web Development`, `UI/UX Design`, `Communication`, `Mathematics`, `Others`) with duplicate-entry protection.
- **Explainable Rule-Based Smart Matching**:
  $$\text{MATCH SCORE} = 0.50 \times \text{Skill Relevance} + 0.20 \times \text{Level Compatibility} + 0.20 \times \text{Availability Overlap} + 0.10 \times \text{Mentor Rating}$$
  Every component is normalized `0–100`, with human-readable match explanations (not ML).
- **Learning Requests & Session Lifecycle**: Send, accept, reject, and cancel requests; schedule Online or In-Person sessions; dual completion confirmation; post-session ratings & reviews.
- **Skill Minutes Economy (Atomic JDBC Transactions)**:
  - New students receive **60 starter Skill Minutes** (non-monetary campus credits).
  - Teaching 1 minute earns 1 Skill Minute; learning 1 minute costs 1 Skill Minute.
  - Credits transfer atomically **only after both learner and mentor confirm completion**, protected by `BEGIN IMMEDIATE` transactions, rollback on insufficient balance, unique `event_key` ledger rows, and database triggers blocking cancelled sessions.
- **Digital Skill Passport & Analytics**: Streams-powered teaching/learning summary, category activity bar chart, top campus mentors, popular skills, and earned achievement badges.
- **Optional Lab 10 TCP Peer Chat Extension**: Standalone `CampusChatExtension.CampusChatServer` and `CampusChatExtension.CampusChatClient` in `com.skillbridge.socket`.

---

## Project Structure

```text
skill_bridge/
├── Database/
│   ├── schema.sql               # 10 normalized SQLite tables, constraints & triggers
│   ├── seed_data.sql            # Sample campus dataset (PBKDF2 hashed passwords)
│   └── init_db.sh               # Initializes/resets Database/skillbridge.db
├── backend/
│   ├── pom.xml                  # Java 21 Maven WAR project
│   ├── scripts/
│   │   └── backend.sh           # Builds WAR and starts/stops Apache Tomcat 10.1
│   └── src/
│       ├── main/java/com/skillbridge/
│       │   ├── model/           # Person, StudentUser, DomainModels (Skill, UserSkill, MatchRecommendation, SkillPassport, etc.)
│       │   ├── exception/       # SkillBridgeException (InvalidSkillException, InsufficientCreditException, etc.)
│       │   ├── dao/             # DatabaseManager, UserAndSkillDaos, SessionAndWalletDaos (JDBC)
│       │   ├── security/        # AuthFilter (with PasswordHasher & TokenService)
│       │   ├── service/         # MatchStrategy, MatchingService, CoreServices, SessionAndAnalyticsServices
│       │   ├── servlet/         # BaseJsonServlet, AuthAndUserServlet, SkillAndMatchServlet, SessionAndWalletServlet
│       │   ├── util/            # AppBootstrap (JsonUtil, ValidationUtil, DatabaseSeeder & listener)
│       │   └── socket/          # CampusChatExtension (TCP Socket chat server & client)
│       └── test/java/com/skillbridge/
├── android/                     # Android Studio Java + XML Material Design application
└── docs/
    ├── LAB_MAPPING.md           # Java Labs 1–12 mapping for viva defense
    ├── API_DOCUMENTATION.md     # REST JSON endpoint specs
    ├── DATABASE_DESIGN.md       # Schema, rules & demo accounts
    ├── TESTING.md               # Verification commands and test results
    └── screenshots/             # screens_overview_1.png & screens_overview_2.png (all 12 UI screens)
```

---

## Quick Start

### 1. Run the Java Backend (Apache Tomcat 10.1)

```bash
# Option A: Build WAR, deploy to Tomcat 10.1, and start server on port 8080
./backend/scripts/backend.sh start

# Stop Tomcat when finished
./backend/scripts/backend.sh stop

# Verify health endpoint
curl http://localhost:8080/api/health
```

To reset and re-seed the SQLite database manually:

```bash
./Database/init_db.sh
```

### 2. Run Backend Automated Tests (`mvn test package`)

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
export PATH="$HOME/.local/share/skillbridge-tools/apache-maven/bin:$JAVA_HOME/bin:$PATH"
cd backend && mvn test package
```

### 3. Build & Run the Android Application

1. Open the `android/` directory in **Android Studio** (or build via CLI).
2. Ensure `android/local.properties` points to your Android SDK (`sdk.dir=/Users/shivram/Library/Android/sdk`).
3. Start an Android Emulator (API 34) — the app defaults to `http://10.0.2.2:8080` to reach Tomcat running on your Mac.
   - To test on a physical Android phone over Wi-Fi, tap the **Settings icon** on the Login screen (or **Backend Server URL Settings** in Profile) and enter `http://<YOUR_PC_LAN_IP>:8080`.
4. Build from CLI:

```bash
cd android
~/.local/share/skillbridge-tools/gradle-8.9/bin/gradle testDebugUnitTest lintDebug assembleDebug
```
5. Launch the Android Emulator:

```bash
~/Library/Android/sdk/emulator/emulator -avd SkillBridge_API34
```

---

## Sample Demonstration Accounts

All demo student accounts share the password **`Student@123`**:

- `shivrams@campus.edu` (Aarav Sharma — CSE Sem 4, `1DS24CS001`, teaches Core Java & SQL, learns Python & UI/UX)
- `diya@campus.edu` (Diya Nair — AIML Sem 4, `1DS24AI014`, teaches Python & ML, learns Core Java)
- `rohan@campus.edu` (Rohan Verma — ISE Sem 4, `1DS24IS022`, teaches UI/UX & Web, learns Core Java)
- `meera@campus.edu` (Meera Kulkarni — CSE Sem 6, `1DS24CS035`, teaches DSA, Discrete Math & Java)
- `karthik@campus.edu` (Karthik Rao — ECE Sem 4, `1DS24EC019`, teaches Presentation & Technical Writing)
- `ananya@campus.edu` (Ananya Iyer — AIML Sem 3, `1DS24AI041`, teaches Git & Web Basics)

---

## Documentation Links

- [Java Labs 1–12 Mapping](docs/LAB_MAPPING.md)
- [API Documentation](docs/API_DOCUMENTATION.md)
- [Database Design & Integrity Rules](docs/DATABASE_DESIGN.md)
- [Testing & Verification Report](docs/TESTING.md)
