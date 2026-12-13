package com.skillbridge.util;

import com.skillbridge.dao.AvailabilityDao;
import com.skillbridge.dao.DatabaseManager;
import com.skillbridge.dao.MatchRequestDao;
import com.skillbridge.dao.ReviewDao;
import com.skillbridge.dao.SessionDao;
import com.skillbridge.dao.SkillDao;
import com.skillbridge.dao.UserDao;
import com.skillbridge.dao.UserSkillDao;
import com.skillbridge.model.LearningSession;
import com.skillbridge.model.MatchRequest;
import com.skillbridge.model.Skill;
import com.skillbridge.model.StudentUser;
import com.skillbridge.security.PasswordHasher;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

/**
 * Seeds SkillBridge with realistic campus demonstration data if the database is empty.
 * Every student account gets a salted PBKDF2 password hash (never plain-text).
 */
public final class DatabaseSeeder {

    private DatabaseSeeder() {
    }

    public static void seedIfEmpty() throws Exception {
        DatabaseManager.initializeSchema();
        UserDao userDao = new UserDao();
        if (userDao.countUsers() > 0) {
            return;
        }

        SkillDao skillDao = new SkillDao();
        UserSkillDao userSkillDao = new UserSkillDao();
        AvailabilityDao availabilityDao = new AvailabilityDao();
        MatchRequestDao requestDao = new MatchRequestDao();
        SessionDao sessionDao = new SessionDao();
        ReviewDao reviewDao = new ReviewDao();

        // 1. Seed 12 Skills across all 7 required categories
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

        // 2. Seed 6 Demo Students (all use demo password "Student@123" stored as PBKDF2 hash)
        String demoHash = PasswordHasher.hashPassword("Student@123");

        StudentUser aarav = seedUser(userDao, "Aarav Sharma", "shivrams@campus.edu", "1DS24CS001", "CSE", 4,
                "Java & Android enthusiast happy to mentor OOP and JDBC projects.", demoHash);
        StudentUser diyas = seedUser(userDao, "Diya Nair", "diya@campus.edu", "1DS24AI014", "AIML", 4,
                "AIML sophomore building ML pipelines and Python tools.", demoHash);
        StudentUser rohan = seedUser(userDao, "Rohan Verma", "rohan@campus.edu", "1DS24IS022", "ISE", 4,
                "Product designer who loves Figma prototyping and frontend craft.", demoHash);
        StudentUser meera = seedUser(userDao, "Meera Kulkarni", "meera@campus.edu", "1DS24CS035", "CSE", 6,
                "Senior peer tutor in DSA, Discrete Math, and competitive coding.", demoHash);
        StudentUser karthik = seedUser(userDao, "Karthik Rao", "karthik@campus.edu", "1DS24EC019", "ECE", 4,
                "Speaker & debate lead helping peers ace presentations and technical writing.", demoHash);
        StudentUser ananya = seedUser(userDao, "Ananya Iyer", "ananya@campus.edu", "1DS24AI041", "AIML", 3,
                "Learning Core Java and SQL while teaching Web basics and Git.", demoHash);

        // 3. Seed TEACH & LEARN skills (matches prompt example: Java <-> Python <-> UI/UX)
        userSkillDao.create(aarav.getId(), skills.get("Java").getId(), "TEACH", "ADVANCED", "Built 3 Java Servlet + SQLite apps");
        userSkillDao.create(aarav.getId(), skills.get("SQL").getId(), "TEACH", "INTERMEDIATE", "Strong with joins and JDBC transactions");
        userSkillDao.create(aarav.getId(), skills.get("Python").getId(), "LEARN", "BEGINNER", "Want to start ML scripting");
        userSkillDao.create(aarav.getId(), skills.get("UIUX").getId(), "LEARN", "BEGINNER", "Improving mobile layouts");

        userSkillDao.create(diyas.getId(), skills.get("Python").getId(), "TEACH", "ADVANCED", "Daily Python & NumPy mentor");
        userSkillDao.create(diyas.getId(), skills.get("ML").getId(), "TEACH", "INTERMEDIATE", "Hands-on scikit-learn labs");
        userSkillDao.create(diyas.getId(), skills.get("Java").getId(), "LEARN", "BEGINNER", "Preparing for 3rd sem Java OOP viva");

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

        // 4. Seed Weekly Availability Slots
        availabilityDao.create(aarav.getId(), "MON", "16:00", "18:00", "BOTH");
        availabilityDao.create(aarav.getId(), "WED", "17:00", "19:00", "ONLINE");
        availabilityDao.create(aarav.getId(), "SAT", "10:00", "13:00", "IN_PERSON");

        availabilityDao.create(diyas.getId(), "MON", "16:30", "18:30", "BOTH");
        availabilityDao.create(diyas.getId(), "THU", "16:00", "18:00", "ONLINE");
        availabilityDao.create(diyas.getId(), "SAT", "11:00", "13:00", "IN_PERSON");

        availabilityDao.create(rohan.getId(), "TUE", "17:00", "19:00", "ONLINE");
        availabilityDao.create(rohan.getId(), "WED", "17:00", "18:30", "BOTH");

        availabilityDao.create(meera.getId(), "MON", "17:00", "19:00", "IN_PERSON");
        availabilityDao.create(meera.getId(), "FRI", "15:00", "17:30", "ONLINE");

        availabilityDao.create(karthik.getId(), "TUE", "16:00", "18:00", "IN_PERSON");
        availabilityDao.create(karthik.getId(), "SAT", "14:00", "16:00", "BOTH");

        availabilityDao.create(ananya.getId(), "WED", "16:00", "18:00", "ONLINE");
        availabilityDao.create(ananya.getId(), "SAT", "10:30", "12:30", "BOTH");

        // 5. Seed Completed Sessions + Settled Skill Minutes + Reviews
        // Session 1: Aarav taught Java to Diya (30 mins) -> Aarav: 90, Diya: 30
        MatchRequest req1 = requestDao.create(
                diyas.getId(), aarav.getId(), skills.get("Java").getId(),
                "2026-12-08 16:30", 30, "IN_PERSON", "Need help with Lab 3 interfaces and polymorphism");
        LearningSession s1 = requestDao.acceptRequestAndCreateSession(
                req1.getId(), "2026-12-08 16:30", "CSE Seminar Hall Room 204");
        sessionDao.confirmSessionAtomic(s1.getId(), diyas.getId());
        sessionDao.confirmSessionAtomic(s1.getId(), aarav.getId());
        reviewDao.create(s1.getId(), diyas.getId(), aarav.getId(), 5,
                "Crystal-clear explanation of Java interfaces and dynamic polymorphism!");

        // Session 2: Diya taught Python to Aarav (30 mins) -> Diya: 60, Aarav: 60
        MatchRequest req2 = requestDao.create(
                aarav.getId(), diyas.getId(), skills.get("Python").getId(),
                "2026-12-10 17:00", 30, "ONLINE", "Walk me through Python dictionaries and list comprehensions");
        LearningSession s2 = requestDao.acceptRequestAndCreateSession(
                req2.getId(), "2026-12-10 17:00", "https://meet.campus.edu/py-diya");
        sessionDao.confirmSessionAtomic(s2.getId(), aarav.getId());
        sessionDao.confirmSessionAtomic(s2.getId(), diyas.getId());
        reviewDao.create(s2.getId(), aarav.getId(), diyas.getId(), 5,
                "Great hands-on exercises and patient debugging tips.");

        // Session 3: Meera taught DSA to Rohan (45 mins) -> Meera: 105, Rohan: 15
        MatchRequest req3 = requestDao.create(
                rohan.getId(), meera.getId(), skills.get("DSA").getId(),
                "2026-12-11 17:30", 45, "IN_PERSON", "BFS and shortest path walkthrough");
        LearningSession s3 = requestDao.acceptRequestAndCreateSession(
                req3.getId(), "2026-12-11 17:30", "Central Library Study Pod B");
        sessionDao.confirmSessionAtomic(s3.getId(), rohan.getId());
        sessionDao.confirmSessionAtomic(s3.getId(), meera.getId());
        reviewDao.create(s3.getId(), rohan.getId(), meera.getId(), 5,
                "Best DSA whiteboard session on campus!");

        // Session 4: Rohan taught UI/UX to Karthik (30 mins) -> Rohan: 45, Karthik: 30
        MatchRequest req4 = requestDao.create(
                karthik.getId(), rohan.getId(), skills.get("UIUX").getId(),
                "2026-12-11 18:30", 30, "ONLINE", "Material card hierarchy and spacing feedback");
        LearningSession s4 = requestDao.acceptRequestAndCreateSession(
                req4.getId(), "2026-12-11 18:30", "https://meet.campus.edu/ux-rohan");
        sessionDao.confirmSessionAtomic(s4.getId(), karthik.getId());
        sessionDao.confirmSessionAtomic(s4.getId(), rohan.getId());
        reviewDao.create(s4.getId(), karthik.getId(), rohan.getId(), 4,
                "Really practical Figma component tips.");

        // 6. Seed Upcoming Scheduled Session (Aarav learning UI/UX from Rohan)
        MatchRequest req5 = requestDao.create(
                aarav.getId(), rohan.getId(), skills.get("UIUX").getId(),
                "2026-12-15 17:30", 30, "ONLINE", "Reviewing SkillBridge Android card layouts");
        requestDao.acceptRequestAndCreateSession(
                req5.getId(), "2026-12-15 17:30", "https://meet.campus.edu/ux-skillbridge");

        // 7. Seed Pending Requests (incoming & outgoing for Aarav)
        requestDao.create(
                ananya.getId(), aarav.getId(), skills.get("Java").getId(),
                "2026-12-16 16:30", 30, "IN_PERSON", "Can we practice JDBC PreparedStatements together?");
        requestDao.create(
                aarav.getId(), meera.getId(), skills.get("DSA").getId(),
                "2026-12-17 17:00", 30, "ONLINE", "Looking for graph traversal practice before lab test");
    }

    private static Skill seedSkill(SkillDao dao, String name, String category, String desc) throws Exception {
        return dao.findByName(name).orElse(dao.create(name, category, desc));
    }

    private static StudentUser seedUser(
            UserDao dao,
            String fullName,
            String email,
            String usn,
            String dept,
            int sem,
            String bio,
            String passwordHash
    ) throws Exception {
        StudentUser user = new StudentUser(fullName, email, usn, dept, sem);
        user.setBio(bio);
        user.setPasswordHash(passwordHash);
        return dao.createStudentWithStarterWallet(user);
    }

    public static void main(String[] args) throws Exception {
        if (args.length > 0 && !args[0].isBlank()) {
            DatabaseManager.configureDatabasePath(args[0]);
        }
        seedIfEmpty();
        System.out.println("SkillBridge database ready at: " + DatabaseManager.resolveDatabasePath());
    }
}
