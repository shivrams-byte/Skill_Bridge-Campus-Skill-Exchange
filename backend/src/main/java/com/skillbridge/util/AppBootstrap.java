package com.skillbridge.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.skillbridge.dao.DatabaseManager;
import com.skillbridge.dao.SessionAndWalletDaos.MatchRequestDao;
import com.skillbridge.dao.SessionAndWalletDaos.ReviewDao;
import com.skillbridge.dao.SessionAndWalletDaos.SessionDao;
import com.skillbridge.dao.UserAndSkillDaos.AvailabilityDao;
import com.skillbridge.dao.UserAndSkillDaos.SkillDao;
import com.skillbridge.dao.UserAndSkillDaos.UserDao;
import com.skillbridge.dao.UserAndSkillDaos.UserSkillDao;
import com.skillbridge.exception.SkillBridgeException.InvalidSkillException;
import com.skillbridge.exception.SkillBridgeException.ValidationException;
import com.skillbridge.model.DomainModels.LearningSession;
import com.skillbridge.model.DomainModels.MatchRequest;
import com.skillbridge.model.DomainModels.Skill;
import com.skillbridge.model.StudentUser;
import com.skillbridge.security.AuthFilter.PasswordHasher;
import com.skillbridge.service.SessionAndAnalyticsServices.BackgroundWorkerService;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Application bootstrap listener, JSON helper, validation helpers, and demo database seeder.
 */
public class AppBootstrap implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        try {
            DatabaseSeeder.seedIfEmpty();
            BackgroundWorkerService.getInstance().start();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to bootstrap SkillBridge backend", ex);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        BackgroundWorkerService.getInstance().stop();
    }

    public static final class JsonUtil {
        private static final Gson GSON = new GsonBuilder().serializeNulls().setPrettyPrinting().create();
        private JsonUtil() { }
        public static String toJson(Object value) { return GSON.toJson(value); }
    }

    public static final class ValidationUtil {
        private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
        private static final Pattern USN_PATTERN = Pattern.compile("^[A-Za-z0-9]{5,20}$");
        private static final Pattern TIME_PATTERN = Pattern.compile("^([01]\\d|2[0-3]):[0-5]\\d$");

        public static final Set<String> ALLOWED_CATEGORIES = Set.of(
                "Programming", "AI/ML", "Web Development", "UI/UX Design", "Communication", "Mathematics", "Others");
        public static final Set<String> ALLOWED_DIRECTIONS = Set.of("TEACH", "LEARN");
        public static final Set<String> ALLOWED_PROFICIENCIES = Set.of("BEGINNER", "INTERMEDIATE", "ADVANCED");
        public static final Set<String> ALLOWED_MODES = Set.of("ONLINE", "IN_PERSON");
        public static final Set<String> ALLOWED_AVAILABILITY_MODES = Set.of("ONLINE", "IN_PERSON", "BOTH");
        public static final Set<String> ALLOWED_DAYS = Set.of("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN");

        private ValidationUtil() { }

        public static String requireNonBlank(String value, String fieldName) throws ValidationException {
            if (value == null || value.trim().isEmpty()) throw new ValidationException(fieldName + " is required.");
            return value.trim();
        }

        public static String requireValidEmail(String email) throws ValidationException {
            String cleaned = requireNonBlank(email, "Email").toLowerCase();
            if (!EMAIL_PATTERN.matcher(cleaned).matches()) throw new ValidationException("Please enter a valid college email address.");
            return cleaned;
        }

        public static String validateOptionalUsn(String usn) throws ValidationException {
            if (usn == null || usn.trim().isEmpty()) return null;
            String cleaned = usn.trim().toUpperCase();
            if (!USN_PATTERN.matcher(cleaned).matches()) {
                throw new ValidationException("USN must be 5 to 20 alphanumeric characters (e.g. 1DS24AI001).");
            }
            return cleaned;
        }

        public static int requireValidSemester(int semester) throws ValidationException {
            if (semester < 1 || semester > 8) throw new ValidationException("Semester must be between 1 and 8.");
            return semester;
        }

        public static String requireValidPassword(String password) throws ValidationException {
            if (password == null || password.length() < 6) throw new ValidationException("Password must be at least 6 characters long.");
            return password;
        }

        public static String requireValidCategory(String category) throws InvalidSkillException {
            if (category == null || category.trim().isEmpty()) throw new InvalidSkillException("Skill category is required.");
            String trimmed = category.trim();
            for (String allowed : ALLOWED_CATEGORIES) {
                if (allowed.equalsIgnoreCase(trimmed)) return allowed;
            }
            throw new InvalidSkillException("Invalid skill category: " + category);
        }

        public static String requireValidDirection(String direction) throws InvalidSkillException {
            if (direction == null || !ALLOWED_DIRECTIONS.contains(direction.trim().toUpperCase())) {
                throw new InvalidSkillException("Skill direction must be TEACH or LEARN.");
            }
            return direction.trim().toUpperCase();
        }

        public static String requireValidProficiency(String proficiency) throws InvalidSkillException {
            if (proficiency == null || !ALLOWED_PROFICIENCIES.contains(proficiency.trim().toUpperCase())) {
                throw new InvalidSkillException("Proficiency must be BEGINNER, INTERMEDIATE, or ADVANCED.");
            }
            return proficiency.trim().toUpperCase();
        }

        public static String requireValidMode(String mode) throws ValidationException {
            if (mode == null || !ALLOWED_MODES.contains(mode.trim().toUpperCase())) {
                throw new ValidationException("Session mode must be ONLINE or IN_PERSON.");
            }
            return mode.trim().toUpperCase();
        }

        public static String requireValidAvailabilityMode(String mode) throws ValidationException {
            if (mode == null || mode.trim().isEmpty()) return "BOTH";
            String upper = mode.trim().toUpperCase();
            if (!ALLOWED_AVAILABILITY_MODES.contains(upper)) {
                throw new ValidationException("Availability mode must be ONLINE, IN_PERSON, or BOTH.");
            }
            return upper;
        }

        public static String requireValidDay(String dayOfWeek) throws ValidationException {
            if (dayOfWeek == null || !ALLOWED_DAYS.contains(dayOfWeek.trim().toUpperCase())) {
                throw new ValidationException("Day must be one of MON, TUE, WED, THU, FRI, SAT, SUN.");
            }
            return dayOfWeek.trim().toUpperCase();
        }

        public static void validateTimeRange(String startTime, String endTime) throws ValidationException {
            String start = requireNonBlank(startTime, "Start time");
            String end = requireNonBlank(endTime, "End time");
            if (!TIME_PATTERN.matcher(start).matches() || !TIME_PATTERN.matcher(end).matches()) {
                throw new ValidationException("Time must be in 24-hour HH:mm format (e.g. 16:00).");
            }
            if (end.compareTo(start) <= 0) throw new ValidationException("End time must be after start time.");
        }

        public static int requireValidDuration(int minutes) throws ValidationException {
            if (minutes < 15 || minutes > 180) throw new ValidationException("Session duration must be between 15 and 180 minutes.");
            return minutes;
        }
    }

    public static final class DatabaseSeeder {
        private DatabaseSeeder() { }

        public static void seedIfEmpty() throws Exception {
            DatabaseManager.initializeSchema();
            UserDao userDao = new UserDao();
            if (userDao.countUsers() > 0) return;

            SkillDao skillDao = new SkillDao();
            UserSkillDao userSkillDao = new UserSkillDao();
            AvailabilityDao availabilityDao = new AvailabilityDao();
            MatchRequestDao requestDao = new MatchRequestDao();
            SessionDao sessionDao = new SessionDao();
            ReviewDao reviewDao = new ReviewDao();

            Map<String, Skill> skills = new HashMap<>();
            skills.put("Java", seedSkill(skillDao, "Core Java & OOP", "Programming", "Object-oriented design, collections, streams, and JVM fundamentals"));
            skills.put("Python", seedSkill(skillDao, "Python Programming", "Programming", "Python syntax, scripting, data structures, and automation"));
            skills.put("DSA", seedSkill(skillDao, "Data Structures & Algorithms", "Programming", "Trees, graphs, dynamic programming, and interview prep"));
            skills.put("ML", seedSkill(skillDao, "Machine Learning Basics", "AI/ML", "Supervised learning, scikit-learn, and model evaluation"));
            skills.put("NLP", seedSkill(skillDao, "Prompt & LLM Engineering", "AI/ML", "Embeddings, RAG workflows, and structured prompting"));
            skills.put("Web", seedSkill(skillDao, "HTML, CSS & REST APIs", "Web Development", "Responsive frontend layout and HTTP backend integration"));
            skills.put("SQL", seedSkill(skillDao, "SQL & Database Design", "Web Development", "ER modeling, normalization, joins, and SQLite/PostgreSQL"));
            skills.put("UIUX", seedSkill(skillDao, "UI/UX Design & Figma", "UI/UX Design", "Wireframing, mobile design systems, and usability testing"));
            skills.put("Speaking", seedSkill(skillDao, "Technical Presentation", "Communication", "Slide storytelling, viva defense, and stage confidence"));
            skills.put("Writing", seedSkill(skillDao, "Technical Writing", "Communication", "Project reports, IEEE formatting, and API documentation"));
            skills.put("Discrete", seedSkill(skillDao, "Discrete Mathematics", "Mathematics", "Graph theory, combinatorics, logic, and recurrence relations"));
            skills.put("Git", seedSkill(skillDao, "Git & GitHub Workflows", "Others", "Branching, pull requests, merge conflict resolution, and CI basics"));

            String demoHash = PasswordHasher.hashPassword("Student@123");
            StudentUser aarav = seedUser(userDao, "Aarav Sharma", "shivrams@campus.edu", "1DS24CS001", "CSE", 4,
                    "Java & Android enthusiast happy to mentor OOP and JDBC projects.", demoHash);
            StudentUser diya = seedUser(userDao, "Diya Nair", "diya@campus.edu", "1DS24AI014", "AIML", 4,
                    "AIML sophomore building ML pipelines and Python tools.", demoHash);
            StudentUser rohan = seedUser(userDao, "Rohan Verma", "rohan@campus.edu", "1DS24IS022", "ISE", 4,
                    "Product designer who loves Figma prototyping and frontend craft.", demoHash);
            StudentUser meera = seedUser(userDao, "Meera Kulkarni", "meera@campus.edu", "1DS24CS035", "CSE", 6,
                    "Senior peer tutor in DSA, Discrete Math, and competitive coding.", demoHash);
            StudentUser karthik = seedUser(userDao, "Karthik Rao", "karthik@campus.edu", "1DS24EC019", "ECE", 4,
                    "Speaker & debate lead helping peers ace presentations and technical writing.", demoHash);
            StudentUser ananya = seedUser(userDao, "Ananya Iyer", "ananya@campus.edu", "1DS24AI041", "AIML", 3,
                    "Learning Core Java and SQL while teaching Web basics and Git.", demoHash);

            userSkillDao.create(aarav.getId(), skills.get("Java").getId(), "TEACH", "ADVANCED", "Built 3 Java Servlet + SQLite apps");
            userSkillDao.create(aarav.getId(), skills.get("SQL").getId(), "TEACH", "INTERMEDIATE", "Strong with joins and JDBC transactions");
            userSkillDao.create(aarav.getId(), skills.get("Python").getId(), "LEARN", "BEGINNER", "Want to start ML scripting");
            userSkillDao.create(aarav.getId(), skills.get("UIUX").getId(), "LEARN", "BEGINNER", "Improving mobile layouts");
            userSkillDao.create(diya.getId(), skills.get("Python").getId(), "TEACH", "ADVANCED", "Daily Python & NumPy mentor");
            userSkillDao.create(diya.getId(), skills.get("ML").getId(), "TEACH", "INTERMEDIATE", "Hands-on scikit-learn labs");
            userSkillDao.create(diya.getId(), skills.get("Java").getId(), "LEARN", "BEGINNER", "Preparing for 3rd sem Java OOP viva");
            userSkillDao.create(rohan.getId(), skills.get("UIUX").getId(), "TEACH", "ADVANCED", "Campus hackathon design lead");
            userSkillDao.create(rohan.getId(), skills.get("Web").getId(), "TEACH", "INTERMEDIATE", "CSS Grid & Material components");
            userSkillDao.create(rohan.getId(), skills.get("Java").getId(), "LEARN", "INTERMEDIATE", "Learning backend Servlets");
            userSkillDao.create(meera.getId(), skills.get("DSA").getId(), "TEACH", "ADVANCED", "Solved 350+ graph and DP problems");
            userSkillDao.create(meera.getId(), skills.get("Discrete").getId(), "TEACH", "ADVANCED", "98/100 in Discrete Math");
            userSkillDao.create(meera.getId(), skills.get("Java").getId(), "TEACH", "ADVANCED", "Java Streams & multithreading mentor");
            userSkillDao.create(meera.getId(), skills.get("NLP").getId(), "LEARN", "BEGINNER", "Exploring RAG architectures");
            userSkillDao.create(karthik.getId(), skills.get("Speaking").getId(), "TEACH", "ADVANCED", "Best speaker award at TechFest");
            userSkillDao.create(karthik.getId(), skills.get("Writing").getId(), "TEACH", "INTERMEDIATE", "IEEE & project report mentor");
            userSkillDao.create(karthik.getId(), skills.get("Python").getId(), "LEARN", "BEGINNER", "Automating lab charts");
            userSkillDao.create(ananya.getId(), skills.get("Git").getId(), "TEACH", "INTERMEDIATE", "Git branching & PR workflows");
            userSkillDao.create(ananya.getId(), skills.get("Web").getId(), "TEACH", "INTERMEDIATE", "HTML/CSS & REST basics");
            userSkillDao.create(ananya.getId(), skills.get("Java").getId(), "LEARN", "BEGINNER", "Needs help with Labs 1-12");

            availabilityDao.create(aarav.getId(), "MON", "16:00", "18:00", "BOTH");
            availabilityDao.create(aarav.getId(), "WED", "17:00", "19:00", "ONLINE");
            availabilityDao.create(aarav.getId(), "SAT", "10:00", "13:00", "IN_PERSON");
            availabilityDao.create(diya.getId(), "MON", "16:30", "18:30", "BOTH");
            availabilityDao.create(diya.getId(), "THU", "16:00", "18:00", "ONLINE");
            availabilityDao.create(diya.getId(), "SAT", "11:00", "13:00", "IN_PERSON");
            availabilityDao.create(rohan.getId(), "TUE", "17:00", "19:00", "ONLINE");
            availabilityDao.create(rohan.getId(), "WED", "17:00", "18:30", "BOTH");
            availabilityDao.create(meera.getId(), "MON", "17:00", "19:00", "IN_PERSON");
            availabilityDao.create(meera.getId(), "FRI", "15:00", "17:30", "ONLINE");
            availabilityDao.create(karthik.getId(), "TUE", "16:00", "18:00", "IN_PERSON");
            availabilityDao.create(karthik.getId(), "SAT", "14:00", "16:00", "BOTH");
            availabilityDao.create(ananya.getId(), "WED", "16:00", "18:00", "ONLINE");
            availabilityDao.create(ananya.getId(), "SAT", "10:30", "12:30", "BOTH");

            MatchRequest r1 = requestDao.create(diya.getId(), aarav.getId(), skills.get("Java").getId(),
                    "2026-12-08 16:30", 30, "IN_PERSON", "Need help with Lab 3 interfaces and polymorphism");
            LearningSession s1 = requestDao.acceptRequestAndCreateSession(r1.getId(), "2026-12-08 16:30", "CSE Seminar Hall Room 204");
            sessionDao.confirmSessionAtomic(s1.getId(), diya.getId());
            sessionDao.confirmSessionAtomic(s1.getId(), aarav.getId());
            reviewDao.create(s1.getId(), diya.getId(), aarav.getId(), 5,
                    "Crystal-clear explanation of Java interfaces and dynamic polymorphism!");

            MatchRequest r2 = requestDao.create(aarav.getId(), diya.getId(), skills.get("Python").getId(),
                    "2026-12-10 17:00", 30, "ONLINE", "Walk me through Python dictionaries and list comprehensions");
            LearningSession s2 = requestDao.acceptRequestAndCreateSession(r2.getId(), "2026-12-10 17:00", "https://meet.campus.edu/py-diya");
            sessionDao.confirmSessionAtomic(s2.getId(), aarav.getId());
            sessionDao.confirmSessionAtomic(s2.getId(), diya.getId());
            reviewDao.create(s2.getId(), aarav.getId(), diya.getId(), 5, "Great hands-on exercises and patient debugging tips.");

            MatchRequest r3 = requestDao.create(rohan.getId(), meera.getId(), skills.get("DSA").getId(),
                    "2026-12-11 17:30", 45, "IN_PERSON", "BFS and shortest path walkthrough");
            LearningSession s3 = requestDao.acceptRequestAndCreateSession(r3.getId(), "2026-12-11 17:30", "Central Library Study Pod B");
            sessionDao.confirmSessionAtomic(s3.getId(), rohan.getId());
            sessionDao.confirmSessionAtomic(s3.getId(), meera.getId());
            reviewDao.create(s3.getId(), rohan.getId(), meera.getId(), 5, "Best DSA whiteboard session on campus!");

            MatchRequest r4 = requestDao.create(karthik.getId(), rohan.getId(), skills.get("UIUX").getId(),
                    "2026-12-11 18:30", 30, "ONLINE", "Material card hierarchy and spacing feedback");
            LearningSession s4 = requestDao.acceptRequestAndCreateSession(r4.getId(), "2026-12-11 18:30", "https://meet.campus.edu/ux-rohan");
            sessionDao.confirmSessionAtomic(s4.getId(), karthik.getId());
            sessionDao.confirmSessionAtomic(s4.getId(), rohan.getId());
            reviewDao.create(s4.getId(), karthik.getId(), rohan.getId(), 4, "Really practical Figma component tips.");

            MatchRequest r5 = requestDao.create(aarav.getId(), rohan.getId(), skills.get("UIUX").getId(),
                    "2026-12-15 17:30", 30, "ONLINE", "Reviewing SkillBridge Android card layouts");
            requestDao.acceptRequestAndCreateSession(r5.getId(), "2026-12-15 17:30", "https://meet.campus.edu/ux-skillbridge");

            requestDao.create(ananya.getId(), aarav.getId(), skills.get("Java").getId(),
                    "2026-12-16 16:30", 30, "IN_PERSON", "Can we practice JDBC PreparedStatements together?");
            requestDao.create(aarav.getId(), meera.getId(), skills.get("DSA").getId(),
                    "2026-12-17 17:00", 30, "ONLINE", "Looking for graph traversal practice before lab test");
        }

        private static Skill seedSkill(SkillDao dao, String name, String category, String desc) throws Exception {
            return dao.findByName(name).orElse(dao.create(name, category, desc));
        }

        private static StudentUser seedUser(UserDao dao, String fullName, String email, String usn,
                                            String dept, int sem, String bio, String passwordHash) throws Exception {
            StudentUser user = new StudentUser(fullName, email, usn, dept, sem);
            user.setBio(bio);
            user.setPasswordHash(passwordHash);
            return dao.createStudentWithStarterWallet(user);
        }

        public static void main(String[] args) throws Exception {
            if (args.length > 0 && !args[0].isBlank()) DatabaseManager.configureDatabasePath(args[0]);
            seedIfEmpty();
            System.out.println("SkillBridge database ready at: " + DatabaseManager.resolveDatabasePath());
        }
    }
}
