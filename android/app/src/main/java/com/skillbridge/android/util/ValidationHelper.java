package com.skillbridge.android.util;

import java.util.regex.Pattern;

/**
 * Reusable client-side validation helpers before sending HTTP requests.
 */
public final class ValidationHelper {
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private ValidationHelper() {
    }

    public static boolean isValidEmail(String email) {
        if (email == null) {
            return false;
        }
        String trimmed = email.trim();
        return !trimmed.isEmpty() && EMAIL_PATTERN.matcher(trimmed).matches();
    }

    public static boolean isValidUsn(String usn) {
        if (usn == null || usn.trim().isEmpty()) {
            return true;
        }
        return usn.trim().matches("^[A-Za-z0-9]{5,20}$");
    }

    public static boolean isValidSemester(String semesterText) {
        try {
            int sem = Integer.parseInt(semesterText.trim());
            return sem >= 1 && sem <= 8;
        } catch (Exception ex) {
            return false;
        }
    }

    public static boolean isValidPassword(String password) {
        return password != null && password.length() >= 6;
    }

    public static boolean isValidDuration(String minutesText) {
        try {
            int min = Integer.parseInt(minutesText.trim());
            return min >= 15 && min <= 180;
        } catch (Exception ex) {
            return false;
        }
    }
}
