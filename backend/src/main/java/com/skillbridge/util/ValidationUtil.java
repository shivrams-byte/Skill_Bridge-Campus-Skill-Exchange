package com.skillbridge.util;

import com.skillbridge.exception.InvalidSkillException;
import com.skillbridge.exception.ValidationException;

import java.util.Set;
import java.util.regex.Pattern;

/**
 * Input validation helpers enforcing email, USN, category, proficiency, and session rules.
 */
public final class ValidationUtil {
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern USN_PATTERN =
            Pattern.compile("^[A-Za-z0-9]{5,20}$");
    private static final Pattern TIME_PATTERN =
            Pattern.compile("^([01]\\d|2[0-3]):[0-5]\\d$");

    public static final Set<String> ALLOWED_CATEGORIES = Set.of(
            "Programming",
            "AI/ML",
            "Web Development",
            "UI/UX Design",
            "Communication",
            "Mathematics",
            "Others"
    );

    public static final Set<String> ALLOWED_DIRECTIONS = Set.of("TEACH", "LEARN");
    public static final Set<String> ALLOWED_PROFICIENCIES = Set.of("BEGINNER", "INTERMEDIATE", "ADVANCED");
    public static final Set<String> ALLOWED_MODES = Set.of("ONLINE", "IN_PERSON");
    public static final Set<String> ALLOWED_AVAILABILITY_MODES = Set.of("ONLINE", "IN_PERSON", "BOTH");
    public static final Set<String> ALLOWED_DAYS = Set.of("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN");

    private ValidationUtil() {
    }

    public static String requireNonBlank(String value, String fieldName) throws ValidationException {
        if (value == null || value.trim().isEmpty()) {
            throw new ValidationException(fieldName + " is required.");
        }
        return value.trim();
    }

    public static String requireValidEmail(String email) throws ValidationException {
        String cleaned = requireNonBlank(email, "Email").toLowerCase();
        if (!EMAIL_PATTERN.matcher(cleaned).matches()) {
            throw new ValidationException("Please enter a valid college email address.");
        }
        return cleaned;
    }

    public static String validateOptionalUsn(String usn) throws ValidationException {
        if (usn == null || usn.trim().isEmpty()) {
            return null;
        }
        String cleaned = usn.trim().toUpperCase();
        if (!USN_PATTERN.matcher(cleaned).matches()) {
            throw new ValidationException("USN must be 5 to 20 alphanumeric characters (e.g. 1DS24AI001).");
        }
        return cleaned;
    }

    public static int requireValidSemester(int semester) throws ValidationException {
        if (semester < 1 || semester > 8) {
            throw new ValidationException("Semester must be between 1 and 8.");
        }
        return semester;
    }

    public static String requireValidPassword(String password) throws ValidationException {
        if (password == null || password.length() < 6) {
            throw new ValidationException("Password must be at least 6 characters long.");
        }
        return password;
    }

    public static String requireValidCategory(String category) throws InvalidSkillException {
        if (category == null || category.trim().isEmpty()) {
            throw new InvalidSkillException("Skill category is required.");
        }
        String trimmed = category.trim();
        for (String allowed : ALLOWED_CATEGORIES) {
            if (allowed.equalsIgnoreCase(trimmed)) {
                return allowed;
            }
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
        if (mode == null || mode.trim().isEmpty()) {
            return "BOTH";
        }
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
        if (end.compareTo(start) <= 0) {
            throw new ValidationException("End time must be after start time.");
        }
    }

    public static int requireValidDuration(int minutes) throws ValidationException {
        if (minutes < 15 || minutes > 180) {
            throw new ValidationException("Session duration must be between 15 and 180 minutes.");
        }
        return minutes;
    }
}
