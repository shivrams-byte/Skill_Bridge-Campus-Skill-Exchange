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
- **`com.skillbridge.SkillBridgeUnitAndDaoTest`**: `8` run, `0` failures, `0` errors, `0` skipped
  - Authentication, salted PBKDF2 hashing, starter 60 Skill Minutes wallet creation, conflict checks (`ConflictException` / `AuthenticationException` / `AuthorizationException`), and token revocation
  - Skill catalog category validation, duplicate listing prevention (`InvalidSkillException`), rule-based weighted matching (`0.50*Skill + 0.20*Level + 0.20*Availability + 0.10*Rating`), polymorphic `MatchStrategy` switching, and Streams-based Skill Passport analytics
  - Self-request rejection, request accept/reject lifecycle, atomic dual-confirmation Skill Minutes transfer (`InsufficientCreditException`, `InvalidSessionException` on duplicate confirm), cancellation block & SQLite trigger, review uniqueness, and `CHECK (balance >= 0)` constraint
- **`com.skillbridge.ServletIntegrationTest`**: `1` run, `0` failures, `0` errors, `0` skipped
  - Boots embedded Apache Tomcat 10.1.34 and executes end-to-end HTTP JSON workflows (`/api/health`, `401` on missing token, `/api/auth/login`, `/api/auth/register`, `/api/matches`, `/api/wallet/{id}`, `/api/analytics/{id}`, `/api/auth/logout` token revocation)
- **Total Backend**: **`9` tests run, `0` failures, `0` errors, `0` skipped** (`BUILD SUCCESS`)
- **Artifact built**: `backend/target/skillbridge.war`

---

## 2. Standalone Apache Tomcat 10.1.63 Verification

Deployed `skillbridge.war` as `ROOT.war` via `./backend/scripts/backend.sh start`:
- `GET http://localhost:8080/api/health` -> `200 OK`, `registeredStudents: 6`, `scheduledSessionsTracked: 1`
- `POST http://localhost:8080/api/auth/login` (`shivrams@campus.edu` / `Student@123`) -> `200 OK` returning bearer token, sanitized `StudentUser`, and `CreditWallet` (`balance: 60`, `totalEarned: 30`, `totalSpent: 30`)
- Verified live `app-debug.apk` on emulator (`SkillBridge_API34`) logged in as `shivrams@campus.edu`

---

## 3. Android Build, Unit Tests & Lint

Command executed in `android/`:

```bash
export JAVA_HOME=/Users/shivram/Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home
export ANDROID_HOME=/Users/shivram/Library/Android/sdk
~/.local/share/skillbridge-tools/gradle-8.9/bin/gradle clean testDebugUnitTest lintDebug assembleDebug
```

Observed results:
- **`com.skillbridge.android.ValidationHelperTest`**: `3` tests run, `0` failures, `0` errors, `0` skipped
- **`lintDebug`**: `BUILD SUCCESSFUL`, **`0` errors** (`224` informational warnings in `android/app/build/reports/lint-results-debug.html`)
- **`assembleDebug`**: `BUILD SUCCESSFUL`, generated `android/app/build/outputs/apk/debug/app-debug.apk`

---

## 4. Live Android Emulator Verification (`SkillBridge_API34`, API 34 arm64-v8a)

Installed `app-debug.apk` onto `emulator-5554` connected to live Apache Tomcat 10.1.63 (`http://10.0.2.2:8080`), cleared app state, and traversed all 12 screens via ADB UI automation while monitoring `adb logcat`:
- Zero fatal exceptions (`adb logcat -d` showed zero `AndroidRuntime:E` or `FATAL EXCEPTION` entries)
- Captured live rendered screens into composite grids in `docs/screenshots/`:
  - `screens_overview_1.png` (Splash, Login, Register, Home Dashboard, Discover Skills, Mentor Profile)
  - `screens_overview_2.png` (Skill Management, Learning Requests, Session Management, Skill Wallet, Digital Skill Passport, Student Profile)

---

## 5. Checks Not Executed

- **Optional Lab 10 TCP Peer Chat interactive CLI run** (`CampusChatExtension.CampusChatServer` / `CampusChatClient`): Compiled successfully via Maven, not executed interactively across two terminals.
- **Automated Android Instrumentation (`connectedAndroidTest` / Espresso)**: Replaced by live ADB UI traversal and visual inspection across all 12 screens above.
