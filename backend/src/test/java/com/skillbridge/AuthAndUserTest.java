package com.skillbridge;

import com.skillbridge.dao.AuthTokenDao;
import com.skillbridge.dao.DatabaseManager;
import com.skillbridge.dao.UserDao;
import com.skillbridge.exception.AuthenticationException;
import com.skillbridge.exception.AuthorizationException;
import com.skillbridge.exception.ConflictException;
import com.skillbridge.model.CreditWallet;
import com.skillbridge.model.StudentUser;
import com.skillbridge.security.TokenService;
import com.skillbridge.service.AuthService;
import com.skillbridge.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AuthAndUserTest {

    @TempDir
    Path tempDir;

    private AuthService authService;
    private UserService userService;
    private UserDao userDao;

    @BeforeEach
    void setUp() throws Exception {
        DatabaseManager.configureDatabasePath(tempDir.resolve("test_auth.db").toString());
        DatabaseManager.initializeSchema();
        authService = new AuthService();
        userService = new UserService();
        userDao = new UserDao();
    }

    @Test
    void registerCreatesHashedPasswordAndStarterWalletOf60Minutes() throws Exception {
        Map<String, Object> result = authService.register(
                "Asha Rao", "asha@campus.edu", "1DS24CS010", "CSE", 3, "Secret@123", "Java learner");

        assertNotNull(result.get("token"));
        StudentUser user = (StudentUser) result.get("user");
        CreditWallet wallet = (CreditWallet) result.get("wallet");

        assertEquals("Asha Rao", user.getFullName());
        assertEquals(60, wallet.getBalance());
        assertEquals(1, wallet.getTransactions().size());
        assertEquals("STARTER_BONUS", wallet.getTransactions().get(0).getTxType());

        // Password stored in DB must never be plain-text
        StudentUser dbUser = userDao.findByEmail("asha@campus.edu").orElseThrow();
        assertNotEquals("Secret@123", dbUser.getPasswordHash());
        assertTrue(dbUser.getPasswordHash().startsWith("pbkdf2_sha256$"));
    }

    @Test
    void duplicateEmailAndDuplicateUsnAreRejected() throws Exception {
        authService.register("Student One", "dup@campus.edu", "1DS24CS100", "CSE", 3, "Secret@123", "");

        assertThrows(ConflictException.class, () ->
                authService.register("Student Two", "DUP@campus.edu", "1DS24CS101", "CSE", 3, "Secret@123", ""));

        assertThrows(ConflictException.class, () ->
                authService.register("Student Three", "other@campus.edu", "1ds24cs100", "ISE", 4, "Secret@123", ""));
    }

    @Test
    void loginRejectsInvalidPasswordAndLogoutRevokesToken() throws Exception {
        authService.register("Ravi Kumar", "ravi@campus.edu", "1DS24AI012", "AIML", 3, "Pass@2026", "");

        assertThrows(AuthenticationException.class, () ->
                authService.login("ravi@campus.edu", "WrongPass"));

        Map<String, Object> loginRes = authService.login("ravi@campus.edu", "Pass@2026");
        String rawToken = (String) loginRes.get("token");

        AuthTokenDao tokenDao = new AuthTokenDao();
        assertTrue(tokenDao.findValidUserIdByTokenHash(TokenService.hashToken(rawToken)).isPresent());

        authService.logout(rawToken);
        assertTrue(tokenDao.findValidUserIdByTokenHash(TokenService.hashToken(rawToken)).isEmpty());
    }

    @Test
    void studentCanEditOwnProfileButNotAnotherStudentsProfile() throws Exception {
        Map<String, Object> u1 = authService.register("User One", "u1@campus.edu", "1DS24CS201", "CSE", 3, "Pass@123", "");
        Map<String, Object> u2 = authService.register("User Two", "u2@campus.edu", "1DS24CS202", "ECE", 3, "Pass@123", "");
        StudentUser s1 = (StudentUser) u1.get("user");
        StudentUser s2 = (StudentUser) u2.get("user");

        StudentUser updated = userService.updateProfile(
                s1.getId(), s1.getId(), "User One Updated", "1DS24CS201", "AIML", 4, "Updated bio");
        assertEquals("User One Updated", updated.getFullName());
        assertEquals(4, updated.getSemester());
        assertTrue(updated.getDisplaySummary().contains("AIML Sem 4"));

        assertThrows(AuthorizationException.class, () ->
                userService.updateProfile(s2.getId(), s1.getId(), "Hacked", "1DS24CS202", "CSE", 3, ""));
    }
}
