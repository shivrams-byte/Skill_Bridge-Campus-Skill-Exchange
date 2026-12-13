package com.skillbridge.service;

import com.skillbridge.dao.SessionAndWalletDaos.ReviewDao;
import com.skillbridge.dao.SessionAndWalletDaos.WalletDao;
import com.skillbridge.dao.UserAndSkillDaos.AuthTokenDao;
import com.skillbridge.dao.UserAndSkillDaos.AvailabilityDao;
import com.skillbridge.dao.UserAndSkillDaos.SkillDao;
import com.skillbridge.dao.UserAndSkillDaos.UserDao;
import com.skillbridge.dao.UserAndSkillDaos.UserSkillDao;
import com.skillbridge.exception.SkillBridgeException.AuthenticationException;
import com.skillbridge.exception.SkillBridgeException.AuthorizationException;
import com.skillbridge.exception.SkillBridgeException.ConflictException;
import com.skillbridge.exception.SkillBridgeException.InvalidSkillException;
import com.skillbridge.exception.SkillBridgeException.ResourceNotFoundException;
import com.skillbridge.exception.SkillBridgeException.ValidationException;
import com.skillbridge.model.DomainModels.AvailabilitySlot;
import com.skillbridge.model.DomainModels.CreditWallet;
import com.skillbridge.model.DomainModels.Skill;
import com.skillbridge.model.DomainModels.UserSkill;
import com.skillbridge.model.StudentUser;
import com.skillbridge.security.AuthFilter.PasswordHasher;
import com.skillbridge.security.AuthFilter.TokenService;
import com.skillbridge.util.AppBootstrap.ValidationUtil;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Core services for Authentication, Student Profiles, Skill Listings, and Wallet lookups (Modules 1, 2, 5).
 */
public final class CoreServices {

    private CoreServices() { }

    public static class AuthService {
        private final UserDao userDao = new UserDao();
        private final AuthTokenDao tokenDao = new AuthTokenDao();
        private final WalletDao walletDao = new WalletDao();

        public Map<String, Object> register(String fullName, String email, String usn, String department,
                                            int semester, String password, String bio)
                throws ValidationException, ConflictException, SQLException {
            String cleanName = ValidationUtil.requireNonBlank(fullName, "Full name");
            String cleanEmail = ValidationUtil.requireValidEmail(email);
            String cleanUsn = ValidationUtil.validateOptionalUsn(usn);
            String cleanDept = ValidationUtil.requireNonBlank(department, "Department");
            int cleanSem = ValidationUtil.requireValidSemester(semester);
            String cleanPassword = ValidationUtil.requireValidPassword(password);

            StudentUser newUser = new StudentUser(cleanName, cleanEmail, cleanUsn, cleanDept, cleanSem);
            newUser.setBio(bio != null ? bio.trim() : "");
            newUser.setPasswordHash(PasswordHasher.hashPassword(cleanPassword));

            StudentUser created = userDao.createStudentWithStarterWallet(newUser);
            return buildAuthResponse(created);
        }

        public Map<String, Object> login(String email, String password)
                throws ValidationException, AuthenticationException, SQLException {
            String cleanEmail = ValidationUtil.requireValidEmail(email);
            if (password == null || password.isEmpty()) throw new ValidationException("Password is required.");

            StudentUser user = userDao.findByEmail(cleanEmail)
                    .orElseThrow(() -> new AuthenticationException("Invalid email or password."));
            if (!PasswordHasher.verifyPassword(password, user.getPasswordHash())) {
                throw new AuthenticationException("Invalid email or password.");
            }
            return buildAuthResponse(user);
        }

        public void logout(String rawToken) throws SQLException {
            if (rawToken != null && !rawToken.isBlank()) {
                tokenDao.revokeTokenHash(TokenService.hashToken(rawToken));
            }
        }

        private Map<String, Object> buildAuthResponse(StudentUser user) throws SQLException {
            String rawToken = TokenService.generateRawToken();
            tokenDao.saveTokenHash(user.getId(), TokenService.hashToken(rawToken), TokenService.computeDefaultExpiryIso());
            CreditWallet wallet;
            try {
                wallet = walletDao.getWalletWithHistory(user.getId());
            } catch (ResourceNotFoundException ex) {
                wallet = new CreditWallet(user.getId(), UserDao.STARTER_SKILL_MINUTES, 0, 0, user.getCreatedAt());
            }
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("token", rawToken);
            payload.put("user", user);
            payload.put("wallet", wallet);
            return payload;
        }
    }

    public static class UserService {
        private final UserDao userDao = new UserDao();
        private final UserSkillDao userSkillDao = new UserSkillDao();
        private final AvailabilityDao availabilityDao = new AvailabilityDao();
        private final ReviewDao reviewDao = new ReviewDao();

        public Map<String, Object> getFullStudentProfile(int userId) throws SQLException, ResourceNotFoundException {
            StudentUser user = userDao.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Student not found."));
            Map<String, Object> profile = new LinkedHashMap<>();
            profile.put("user", user);
            profile.put("skills", userSkillDao.findByUserId(userId));
            profile.put("availability", availabilityDao.findByUserId(userId));
            profile.put("reviews", reviewDao.findByRevieweeId(userId));
            return profile;
        }

        public StudentUser updateProfile(int targetUserId, int authUserId, String fullName, String usn,
                                         String department, int semester, String bio)
                throws AuthorizationException, ValidationException, ConflictException, ResourceNotFoundException, SQLException {
            if (targetUserId != authUserId) throw new AuthorizationException("You can only edit your own student profile.");
            userDao.findById(targetUserId).orElseThrow(() -> new ResourceNotFoundException("Student not found."));
            return userDao.updateProfile(
                    targetUserId,
                    ValidationUtil.requireNonBlank(fullName, "Full name"),
                    ValidationUtil.validateOptionalUsn(usn),
                    ValidationUtil.requireNonBlank(department, "Department"),
                    ValidationUtil.requireValidSemester(semester),
                    bio);
        }

        public List<AvailabilitySlot> getAvailability(int userId) throws SQLException, ResourceNotFoundException {
            userDao.findById(userId).orElseThrow(() -> new ResourceNotFoundException("Student not found."));
            return availabilityDao.findByUserId(userId);
        }

        public AvailabilitySlot addAvailability(int targetUserId, int authUserId, String dayOfWeek,
                                                String startTime, String endTime, String preferredMode)
                throws AuthorizationException, ValidationException, ConflictException, SQLException {
            if (targetUserId != authUserId) throw new AuthorizationException("You can only manage your own availability schedule.");
            String cleanDay = ValidationUtil.requireValidDay(dayOfWeek);
            ValidationUtil.validateTimeRange(startTime, endTime);
            String cleanMode = ValidationUtil.requireValidAvailabilityMode(preferredMode);
            return availabilityDao.create(targetUserId, cleanDay, startTime.trim(), endTime.trim(), cleanMode);
        }

        public void deleteAvailability(int targetUserId, int authUserId, int slotId)
                throws AuthorizationException, ResourceNotFoundException, SQLException {
            if (targetUserId != authUserId) throw new AuthorizationException("You can only delete your own availability slots.");
            if (!availabilityDao.delete(slotId, targetUserId)) throw new ResourceNotFoundException("Availability slot not found.");
        }
    }

    public static class SkillService {
        private final SkillDao skillDao = new SkillDao();
        private final UserSkillDao userSkillDao = new UserSkillDao();

        public List<Skill> listCatalog(String category, String query) throws SQLException {
            return skillDao.findAll(category, query);
        }

        public Skill createCatalogSkill(String name, String category, String description)
                throws InvalidSkillException, ValidationException, ConflictException, SQLException {
            return skillDao.create(
                    ValidationUtil.requireNonBlank(name, "Skill name"),
                    ValidationUtil.requireValidCategory(category),
                    description);
        }

        public List<UserSkill> listUserSkills(int userId) throws SQLException {
            return userSkillDao.findByUserId(userId);
        }

        public UserSkill addUserSkill(int userId, Integer skillId, String customSkillName, String customCategory,
                                      String direction, String proficiency, String experienceNotes)
                throws InvalidSkillException, ValidationException, ResourceNotFoundException, ConflictException, SQLException {
            String cleanDirection = ValidationUtil.requireValidDirection(direction);
            String cleanProficiency = ValidationUtil.requireValidProficiency(proficiency);

            int resolvedSkillId;
            if (skillId != null && skillId > 0) {
                resolvedSkillId = skillDao.findById(skillId)
                        .orElseThrow(() -> new ResourceNotFoundException("Selected skill does not exist.")).getId();
            } else {
                String cleanName = ValidationUtil.requireNonBlank(customSkillName, "Skill name");
                String cleanCat = ValidationUtil.requireValidCategory(
                        customCategory != null && !customCategory.isBlank() ? customCategory : "Others");
                Skill existing = skillDao.findByName(cleanName).orElse(null);
                resolvedSkillId = existing != null ? existing.getId() : skillDao.create(cleanName, cleanCat, "").getId();
            }
            return userSkillDao.create(userId, resolvedSkillId, cleanDirection, cleanProficiency, experienceNotes);
        }

        public UserSkill updateUserSkill(int userSkillId, int actorUserId, String proficiency, String experienceNotes)
                throws InvalidSkillException, ResourceNotFoundException, AuthorizationException, SQLException {
            UserSkill existing = userSkillDao.findById(userSkillId)
                    .orElseThrow(() -> new ResourceNotFoundException("Skill listing not found."));
            if (existing.getUserId() != actorUserId) throw new AuthorizationException("You can only edit your own skill listings.");
            return userSkillDao.update(userSkillId, ValidationUtil.requireValidProficiency(proficiency), experienceNotes);
        }

        public void deleteUserSkill(int userSkillId, int actorUserId)
                throws ResourceNotFoundException, AuthorizationException, SQLException {
            UserSkill existing = userSkillDao.findById(userSkillId)
                    .orElseThrow(() -> new ResourceNotFoundException("Skill listing not found."));
            if (existing.getUserId() != actorUserId) throw new AuthorizationException("You can only delete your own skill listings.");
            userSkillDao.delete(userSkillId);
        }
    }

    public static class WalletService {
        private final WalletDao walletDao = new WalletDao();

        public CreditWallet getWallet(int targetUserId, int authUserId)
                throws AuthorizationException, ResourceNotFoundException, SQLException {
            if (targetUserId != authUserId) throw new AuthorizationException("You can only view your own Skill Minutes wallet.");
            return walletDao.getWalletWithHistory(targetUserId);
        }
    }
}
