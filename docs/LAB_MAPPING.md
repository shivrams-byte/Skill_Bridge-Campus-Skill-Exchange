# Java OOPS Lab 1–12 Mapping (`1BAIL306`)

This document maps each laboratory concept from **OOPs with Java Programming (`1BAIL306`)** to its exact implementation inside **SkillBridge**.

---

## Lab Summary Table

| Lab | Syllabus Topic (`1BAIL306`) | SkillBridge Files & Concrete Concepts |
|---|---|---|
| **Lab 1** | Toolchain, Classes, Objects & Constructors (`this()`) | `backend/pom.xml`, `.gitignore`, `Person.java`, `StudentUser.java`, `DomainModels.java` |
| **Lab 2** | Inheritance, Method Overloading & Overriding | `Person.java`, `StudentUser.java` (`extends Person`, `@Override getDisplaySummary()`, overloaded `matchesQuery(...)`) |
| **Lab 3** | Packages, Interfaces & Dynamic Polymorphism | `MatchStrategy.java`, `MatchingService.java` (`WeightedRuleMatchStrategy`, `AvailabilityFirstMatchStrategy`) |
| **Lab 4** | Built-in & User-defined Exceptions | `SkillBridgeException.java` (`InvalidSkillException`, `InsufficientCreditException`, `InvalidSessionException`, etc.) |
| **Lab 5** | Generics & Collections Framework | `DomainModels.ApiResponse<T>`, `ApiCallback<T>`, `List`/`ArrayList`, `Map`/`HashMap`, `Set`/`HashSet` |
| **Lab 6** | Functional Programming (`Predicate`, `Function`, `Consumer`, Lambdas) | `MatchingService.java`, `SessionAndAnalyticsServices.java`, `BaseJsonServlet.java` (`@FunctionalInterface ServletAction`) |
| **Lab 7** | Streams API (Performance / Activity Analysis) | `SessionAndAnalyticsServices.AnalyticsService` (`stream()`, `filter()`, `mapToInt()`, `average()`, `groupingBy()`, `sorted()`, `limit()`) |
| **Lab 8** | Multithreading & Thread-Safe Coordination | `SessionAndAnalyticsServices.BackgroundWorkerService`, `MatchingService.java`, Android `ApiClient.java` (`ExecutorService`) |
| **Lab 9** | GUI & Event-Driven Handling (Android UI) | `android/.../ui/*.java` & `res/layout/*.xml` (Material buttons, `TextWatcher`, `ChipGroup`, `TabLayout`, `BottomNavigationView`) |
| **Lab 10** | TCP Client-Server & Chat *(Optional Extension)* | `CampusChatExtension.java` (`CampusChatServer` & `CampusChatClient`) |
| **Lab 11** | JDBC CRUD & Transactions (SQLite) | `DatabaseManager.java`, `UserAndSkillDaos.java`, `SessionAndWalletDaos.java` (`PreparedStatement`, `ResultSet`, JDBC transactions) |
| **Lab 12** | Jakarta Servlet Web Application (Tomcat 10.1+) | `BaseJsonServlet`, `AuthAndUserServlet`, `SkillAndMatchServlet`, `SessionAndWalletServlet`, `AuthFilter`, `AppBootstrap`, `web.xml` |

---

## Detailed Explanation for Viva / Examiner Defense

### Lab 1 — Toolchain, Classes, Objects, Constructors & Constructor Chaining
- **Toolchain**: Compiled and tested with **Eclipse Temurin JDK 21**, **Apache Maven 3.9.16** (`backend/pom.xml`), and tracked in **Git**.
- **Constructor Chaining (`this(...)`)**:
  - `backend/src/main/java/com/skillbridge/model/Person.java`: `Person()` chains via `this("", "")` to `Person(String, String)`, which chains via `this(0, fullName, email, "")` to the canonical 4-argument constructor.
  - `backend/src/main/java/com/skillbridge/model/StudentUser.java`: `StudentUser()` chains to the 5-argument registration constructor, which chains to the 9-argument canonical constructor calling `super(id, fullName, email, createdAt)`.

### Lab 2 — Inheritance, Method Overriding & Method Overloading
- **Inheritance**: `StudentUser extends Person`.
- **Method Overriding (`@Override`)**: `StudentUser.getDisplaySummary()` overrides `Person.getDisplaySummary()` to format USN, department, and semester alongside the student's name.
- **Method Overloading**:
  - `Person.matchesQuery(String keyword)`
  - `Person.matchesQuery(String keyword, boolean includeEmail)`
  - `StudentUser.matchesQuery(String keyword, String departmentFilter)`

### Lab 3 — Packages, Interfaces & Dynamic Polymorphism
- **Packages**: Source files are modularized across `com.skillbridge.model`, `dao`, `service`, `servlet`, `exception`, `security`, `util`, and `socket` (and `model`, `network`, `service`, `adapter`, `ui`, `util` in Android).
- **Interface & Dynamic Polymorphism**:
  - `MatchStrategy` (`backend/src/main/java/com/skillbridge/service/MatchStrategy.java`) defines `scoreMentor(...)`.
  - `MatchingService.WeightedRuleMatchStrategy` implements the default `0.50 / 0.20 / 0.20 / 0.10` weighted formula.
  - `MatchingService.AvailabilityFirstMatchStrategy` implements `MatchStrategy` with schedule-prioritized weights (`0.40 / 0.15 / 0.35 / 0.10`).
  - `MatchingService.selectStrategy(strategyKey)` returns a `MatchStrategy` reference resolved dynamically at runtime.

### Lab 4 — Built-in and User-defined Exceptions
- **User-defined Exceptions** (`backend/src/main/java/com/skillbridge/exception/SkillBridgeException.java`):
  - `SkillBridgeException` (base custom exception storing `httpStatus` and `errorCode`)
  - `InvalidSkillException` (invalid skill category/direction/duplicate listing)
  - `InsufficientCreditException` (thrown inside atomic session confirmation when `balance < durationMinutes`)
  - `InvalidSessionException` (confirming cancelled/already-settled session, duplicate confirmation)
  - `AuthenticationException`, `AuthorizationException`, `ValidationException`, `ConflictException`, `ResourceNotFoundException`
- **Built-in Exceptions**: `NumberFormatException` (`BaseJsonServlet.parsePositiveId`), `SQLException` (caught/rolled back in `SessionAndWalletDaos.SessionDao` & `UserAndSkillDaos.UserDao`), `InterruptedException` & `ExecutionException` (`MatchingService`).

### Lab 5 — Generics and Collections Framework
- **Generics**: `DomainModels.ApiResponse<T>` (backend), `ApiResponse<T>` and `ApiCallback<T>` (Android) parameterize API response payloads safely at compile time.
- **Collections**: `ArrayList<T>` / `List<T>`, `HashMap<Integer, StudentUser>`, `HashMap<Integer, List<UserSkill>>`, `LinkedHashMap<String, Object>`, and `HashSet<Integer>` in `MatchingService`, `SessionAndAnalyticsServices`, and adapters.

### Lab 6 — Functional Programming
- `MatchingService.java` defines composable `Predicate<UserSkill>` filters (`notSameUser.and(matchesSkillId).and(matchesCategory).and(matchesProficiency)`), `Function<MatchRecommendation, String>` for score explanation strings, and `Consumer<MatchRecommendation>` to attach the formula summary.
- `BaseJsonServlet.java` defines `@FunctionalInterface ServletAction` used via lambdas across every Servlet endpoint.

### Lab 7 — Streams API
- `SessionAndAnalyticsServices.AnalyticsService.buildPassport(int userId)` uses Java Streams extensively:
  - `.filter(...).map(...).distinct().collect(Collectors.toList())` for taught/learned skill names.
  - `.mapToInt(LearningSession::getDurationMinutes).sum()` for total teaching and learning minutes.
  - `.mapToInt(Review::getRating).average().orElse(0.0)` for average mentor rating.
  - `Collectors.groupingBy(..., Collectors.summingInt(...))` for activity chart breakdown.
  - `.sorted(Comparator...).limit(...)` for Top Campus Mentors and Popular Campus Skills.

### Lab 8 — Multithreading
- `SessionAndAnalyticsServices.BackgroundWorkerService` creates daemon `ScheduledExecutorService` and `ExecutorService` threads to periodically compute upcoming session reminders into a thread-safe `ConcurrentHashMap`, using `synchronized refreshUpcomingReminders()`.
- `MatchingService.java` submits candidate mentor scoring tasks (`Callable<MatchRecommendation>`) to a fixed 4-thread `ExecutorService`.
- Android `ApiClient.java` runs HTTP requests on a 4-thread `ExecutorService` and posts UI updates back to `Looper.getMainLooper()`.

### Lab 9 — GUI and Event Handling
- Implemented via native Android Material Design XML layouts and Java event listeners (no desktop Swing inside the mobile app):
  - `setOnClickListener` (buttons/cards across all 12 screens)
  - `addTextChangedListener` & `setOnEditorActionListener` (`DiscoverFragment`)
  - `setOnCheckedStateChangeListener` (`ChipGroup` filters)
  - `addOnTabSelectedListener` (`SkillManagementActivity`, `RequestsFragment`, `SessionsActivity`)
  - `setOnItemSelectedListener` (`BottomNavigationView` in `MainActivity`)

### Lab 10 — TCP Client-Server Chat *(Optional Extension)*
- `backend/src/main/java/com/skillbridge/socket/CampusChatExtension.java` (`CampusChatServer` with `ServerSocket(5050)`, `ExecutorService`, `BufferedReader`, `PrintWriter`, and `CampusChatClient` using `Socket`).

### Lab 11 — JDBC CRUD & Transactions
- `DatabaseManager.java` connects to `skillbridge.db` via `org.xerial:sqlite-jdbc` with `PRAGMA foreign_keys = ON`.
- All 9 DAOs (grouped cleanly inside `UserAndSkillDaos.java` and `SessionAndWalletDaos.java`) use `PreparedStatement`, `ResultSet`, and `try-with-resources`.
- `UserDao.createStudentWithStarterWallet`, `MatchRequestDao.acceptRequestAndCreateSession`, and `SessionDao.confirmSessionAtomic` use JDBC transactions (`setAutoCommit(false)`, `commit()`, `rollback()`).

### Lab 12 — Jakarta Servlet Web Application
- Uses `jakarta.servlet.*` and `jakarta.servlet.http.HttpServlet` (`servlet-api 6.0.0`) configured via `backend/src/main/webapp/WEB-INF/web.xml` and deployed onto **Apache Tomcat 10.1.63**.
