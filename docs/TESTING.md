# SkillBridge Testing & Verification Report

All automated tests, builds, lint checks, Tomcat deployment checks, and live Android Emulator UI checks below were executed after the final source code edit.

---

## 1. Backend JUnit 5 & Embedded Tomcat Tests (`mvn test package`)

Command executed in `backend/`:

```bash
export JAVA_HOME=/Users/shivram/Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home
export PATH="$HOME/.local/share/skillbridge-tools/apache-maven/bin:$JAVA_HOME/bin:$PATH"
mvn test package
```

Observed results:
- **`com.skillbridge.AuthAndUserTest`**: `4` run, `0` failures, `0` errors, `0` skipped
  - Student registration creates salted PBKDF2 password hash (never plain-text) and 60 starter Skill Minutes + `STARTER_BONUS` transaction
  - Duplicate email and duplicate USN rejected with `ConflictException`
  - Invalid login rejected with `AuthenticationException`; logout revokes SHA-256 token hash immediately
  - Profile editing allowed for owner and blocked (`AuthorizationException`) for other students
- **`com.skillbridge.SkillAndMatchingTest`**: `3` run, `0` failures, `0` errors, `0` skipped
  - Skill catalog category validation & duplicate `(user_id, skill_id, direction)` rejection (`InvalidSkillException`)
  - Weighted rule-based matching (`0.50*Skill + 0.20*Level + 0.20*Availability + 0.10*Rating`), normalized `0–100`, self-exclusion, and polymorphic `MatchStrategy` switching
  - Digital Skill Passport Streams computation and badge unlocking
- **`com.skillbridge.SessionAndWalletTransactionTest`**: `5` run, `0` failures, `0` errors, `0` skipped
  - Self-request rejection and request rejection workflow
  - Request acceptance atomically creates `SCHEDULED` session
  - Dual confirmation transfers Skill Minutes atomically (debit learner, credit mentor, unique `event_key` rows) and rejects duplicate confirmations (`InvalidSessionException`)
  - Insufficient balance rolls back confirmation flag and wallet balances atomically (`InsufficientCreditException`)
  - Cancelled sessions cannot be confirmed, cannot be reviewed, and database trigger blocks credit insertion
  - Review rating range (`1..5`) and once-per-participant-per-session duplicate rejection
  - SQLite `CHECK (balance >= 0)` rejects negative wallet balances
- **`com.skillbridge.ServletIntegrationTest`**: `1` run, `0` failures, `0` errors, `0` skipped
  - Boots embedded Apache Tomcat 10.1.34 and executes end-to-end HTTP JSON workflows (`/api/health`, `401` on missing token, `/api/auth/login`, `/api/auth/register`, `/api/matches`, `/api/wallet/{id}`, `/api/analytics/{id}`, `/api/auth/logout` token revocation)
- **Total Backend**: **`13` tests run, `0` failures, `0` errors, `0` skipped** (`BUILD SUCCESS`)
- **Artifact built**: `backend/target/skillbridge.war`

---

## 2. Standalone Apache Tomcat 10.1.63 Verification

Deployed `skillbridge.war` as `ROOT.war` via `./backend/scripts/run_backend.sh`:
- `GET http://localhost:8080/api/health` -> `200 OK`, `registeredStudents: 6`, `scheduledSessionsTracked: 1`
- `POST http://localhost:8080/api/auth/login` (`shivrams@campus.edu` / `Student@123`) -> `200 OK` returning bearer token, sanitized `StudentUser`, and `CreditWallet` (`balance: 60`, `totalEarned: 30`, `totalSpent: 30`)
- Verified live `app-debug.apk` on emulator (`SkillBridge_API34`) logged in as `shivrams@campus.edu`

---

## 3. Android Build, Unit Tests & Lint

Command executed in `android/`:

```bash
export JAVA_HOME=/Users/shivram/Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home
export ANDROID_HOME=/Users/shivram/Library/Android/sdk
~/.local/share/skillbridge-tools/gradle-8.9/bin/gradle testDebugUnitTest lintDebug assembleDebug
```

Observed results:
- **`com.skillbridge.android.ValidationHelperTest`**: `3` tests run, `0` failures, `0` errors, `0` skipped
- **`lintDebug`**: `BUILD SUCCESSFUL`, **`0` errors** (`234` informational warnings in `android/app/build/reports/lint-results-debug.html`)
- **`assembleDebug`**: `BUILD SUCCESSFUL`, generated `android/app/build/outputs/apk/debug/app-debug.apk`

---

## 4. Live Android Emulator Verification (`SkillBridge_API34`, API 34 arm64-v8a)

Installed `app-debug.apk` onto `emulator-5554` connected to live Apache Tomcat 10.1.63 (`http://10.0.2.2:8080`), cleared app state, and traversed all 12 screens via ADB UI automation while monitoring `adb logcat`:
- Zero fatal exceptions (`adb logcat -d -s AndroidRuntime:E` produced empty output)
- Captured live rendered screenshots in `docs/screenshots/`:
  - `01_splash.png`, `02_login.png`, `03_register.png`
  - `04_home_dashboard.png`, `05_discover_skills.png`, `06_mentor_profile.png`
  - `07_skill_management.png`, `08_learning_requests.png`, `09_session_management.png`
  - `10_skill_wallet.png`, `11_skill_passport.png`, `12_student_profile.png`

---

## 5. Checks Not Executed

- **Optional Lab 10 TCP Peer Chat interactive CLI run** (`CampusChatServer` / `CampusChatClient`): Compiled successfully via Maven, not executed interactively across two terminals.
- **Automated Android Instrumentation (`connectedAndroidTest` / Espresso)**: Replaced by live ADB UI traversal and visual inspection across all 12 screens above.
