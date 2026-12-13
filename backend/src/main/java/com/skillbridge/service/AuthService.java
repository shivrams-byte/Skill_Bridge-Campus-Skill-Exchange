package com.skillbridge.service;

import com.skillbridge.dao.AuthTokenDao;
import com.skillbridge.dao.UserDao;
import com.skillbridge.dao.WalletDao;
import com.skillbridge.exception.AuthenticationException;
import com.skillbridge.exception.ConflictException;
import com.skillbridge.exception.ResourceNotFoundException;
import com.skillbridge.exception.ValidationException;
import com.skillbridge.model.CreditWallet;
import com.skillbridge.model.StudentUser;
import com.skillbridge.security.PasswordHasher;
import com.skillbridge.security.TokenService;
import com.skillbridge.util.ValidationUtil;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Handles student registration, login, salted password verification, and token lifecycle (Module 1).
 */
public class AuthService {
    private final UserDao userDao = new UserDao();
    private final AuthTokenDao tokenDao = new AuthTokenDao();
    private final WalletDao walletDao = new WalletDao();

    public Map<String, Object> register(
            String fullName,
            String email,
            String usn,
            String department,
            int semester,
            String password,
            String bio
    ) throws ValidationException, ConflictException, SQLException {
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
        String rawToken = issueToken(created.getId());
        CreditWallet wallet;
        try {
            wallet = walletDao.getWalletWithHistory(created.getId());
        } catch (ResourceNotFoundException ex) {
            wallet = new CreditWallet(created.getId(), UserDao.STARTER_SKILL_MINUTES, 0, 0, created.getCreatedAt());
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("token", rawToken);
        payload.put("user", created);
        payload.put("wallet", wallet);
        return payload;
    }

    public Map<String, Object> login(String email, String password)
            throws ValidationException, AuthenticationException, SQLException {
        String cleanEmail = ValidationUtil.requireValidEmail(email);
        if (password == null || password.isEmpty()) {
            throw new ValidationException("Password is required.");
        }

        StudentUser user = userDao.findByEmail(cleanEmail)
                .orElseThrow(() -> new AuthenticationException("Invalid email or password."));

        if (!PasswordHasher.verifyPassword(password, user.getPasswordHash())) {
            throw new AuthenticationException("Invalid email or password.");
        }

        String rawToken = issueToken(user.getId());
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

    public void logout(String rawToken) throws SQLException {
        if (rawToken != null && !rawToken.isBlank()) {
            tokenDao.revokeTokenHash(TokenService.hashToken(rawToken));
        }
    }

    private String issueToken(int userId) throws SQLException {
        String rawToken = TokenService.generateRawToken();
        String hash = TokenService.hashToken(rawToken);
        String expiresAt = TokenService.computeDefaultExpiryIso();
        tokenDao.saveTokenHash(userId, hash, expiresAt);
        return rawToken;
    }
}
