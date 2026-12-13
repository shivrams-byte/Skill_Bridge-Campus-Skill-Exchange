package com.skillbridge.service;

import com.skillbridge.dao.AvailabilityDao;
import com.skillbridge.dao.ReviewDao;
import com.skillbridge.dao.UserDao;
import com.skillbridge.dao.UserSkillDao;
import com.skillbridge.exception.AuthorizationException;
import com.skillbridge.exception.ConflictException;
import com.skillbridge.exception.ResourceNotFoundException;
import com.skillbridge.exception.ValidationException;
import com.skillbridge.model.AvailabilitySlot;
import com.skillbridge.model.Review;
import com.skillbridge.model.StudentUser;
import com.skillbridge.model.UserSkill;
import com.skillbridge.util.ValidationUtil;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Manages student profile views, profile updates, and weekly availability slots (Module 1).
 */
public class UserService {
    private final UserDao userDao = new UserDao();
    private final UserSkillDao userSkillDao = new UserSkillDao();
    private final AvailabilityDao availabilityDao = new AvailabilityDao();
    private final ReviewDao reviewDao = new ReviewDao();

    public Map<String, Object> getFullStudentProfile(int userId) throws SQLException, ResourceNotFoundException {
        StudentUser user = userDao.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));
        List<UserSkill> skills = userSkillDao.findByUserId(userId);
        List<AvailabilitySlot> availability = availabilityDao.findByUserId(userId);
        List<Review> reviews = reviewDao.findByRevieweeId(userId);

        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("user", user);
        profile.put("skills", skills);
        profile.put("availability", availability);
        profile.put("reviews", reviews);
        return profile;
    }

    public StudentUser updateProfile(
            int targetUserId,
            int authenticatedUserId,
            String fullName,
            String usn,
            String department,
            int semester,
            String bio
    ) throws AuthorizationException, ValidationException, ConflictException, ResourceNotFoundException, SQLException {
        if (targetUserId != authenticatedUserId) {
            throw new AuthorizationException("You can only edit your own student profile.");
        }
        userDao.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));

        String cleanName = ValidationUtil.requireNonBlank(fullName, "Full name");
        String cleanUsn = ValidationUtil.validateOptionalUsn(usn);
        String cleanDept = ValidationUtil.requireNonBlank(department, "Department");
        int cleanSem = ValidationUtil.requireValidSemester(semester);
        return userDao.updateProfile(targetUserId, cleanName, cleanUsn, cleanDept, cleanSem, bio);
    }

    public List<AvailabilitySlot> getAvailability(int userId) throws SQLException, ResourceNotFoundException {
        userDao.findById(userId).orElseThrow(() -> new ResourceNotFoundException("Student not found."));
        return availabilityDao.findByUserId(userId);
    }

    public AvailabilitySlot addAvailability(
            int targetUserId,
            int authenticatedUserId,
            String dayOfWeek,
            String startTime,
            String endTime,
            String preferredMode
    ) throws AuthorizationException, ValidationException, ConflictException, SQLException {
        if (targetUserId != authenticatedUserId) {
            throw new AuthorizationException("You can only manage your own availability schedule.");
        }
        String cleanDay = ValidationUtil.requireValidDay(dayOfWeek);
        ValidationUtil.validateTimeRange(startTime, endTime);
        String cleanMode = ValidationUtil.requireValidAvailabilityMode(preferredMode);
        return availabilityDao.create(targetUserId, cleanDay, startTime.trim(), endTime.trim(), cleanMode);
    }

    public void deleteAvailability(int targetUserId, int authenticatedUserId, int slotId)
            throws AuthorizationException, ResourceNotFoundException, SQLException {
        if (targetUserId != authenticatedUserId) {
            throw new AuthorizationException("You can only delete your own availability slots.");
        }
        if (!availabilityDao.delete(slotId, targetUserId)) {
            throw new ResourceNotFoundException("Availability slot not found.");
        }
    }
}
