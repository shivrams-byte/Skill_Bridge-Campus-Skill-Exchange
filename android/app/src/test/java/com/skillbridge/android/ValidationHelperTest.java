package com.skillbridge.android;

import com.skillbridge.android.util.ValidationHelper;
import org.junit.Test;

import static org.junit.Assert.*;

public class ValidationHelperTest {

    @Test
    public void emailValidationWorks() {
        assertTrue(ValidationHelper.isValidEmail("shivrams@campus.edu"));
        assertFalse(ValidationHelper.isValidEmail("not-an-email"));
        assertFalse(ValidationHelper.isValidEmail(""));
    }

    @Test
    public void usnAndSemesterValidationWork() {
        assertTrue(ValidationHelper.isValidUsn("1DS24AI014"));
        assertFalse(ValidationHelper.isValidUsn("12"));
        assertTrue(ValidationHelper.isValidSemester("4"));
        assertFalse(ValidationHelper.isValidSemester("9"));
        assertFalse(ValidationHelper.isValidSemester("abc"));
    }

    @Test
    public void passwordAndDurationValidationWork() {
        assertTrue(ValidationHelper.isValidPassword("Student@123"));
        assertFalse(ValidationHelper.isValidPassword("123"));
        assertTrue(ValidationHelper.isValidDuration("30"));
        assertFalse(ValidationHelper.isValidDuration("5"));
        assertFalse(ValidationHelper.isValidDuration("240"));
    }
}
