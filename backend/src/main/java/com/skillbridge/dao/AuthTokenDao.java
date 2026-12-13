package com.skillbridge.dao;

import com.skillbridge.security.TokenService;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/**
 * JDBC DAO for hashed authentication tokens (supports expiration and logout revocation).
 */
public class AuthTokenDao {

    public void saveTokenHash(int userId, String tokenHash, String expiresAtIso) throws SQLException {
        String sql = "INSERT INTO auth_tokens (user_id, token_hash, expires_at, revoked) VALUES (?, ?, ?, 0)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, tokenHash);
            ps.setString(3, expiresAtIso);
            ps.executeUpdate();
        }
    }

    public Optional<Integer> findValidUserIdByTokenHash(String tokenHash) throws SQLException {
        String sql = "SELECT user_id, expires_at, revoked FROM auth_tokens WHERE token_hash = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tokenHash);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                if (rs.getInt("revoked") == 1) {
                    return Optional.empty();
                }
                String expiresAt = rs.getString("expires_at");
                if (TokenService.isExpired(expiresAt)) {
                    return Optional.empty();
                }
                return Optional.of(rs.getInt("user_id"));
            }
        }
    }

    public void revokeTokenHash(String tokenHash) throws SQLException {
        String sql = "UPDATE auth_tokens SET revoked = 1 WHERE token_hash = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tokenHash);
            ps.executeUpdate();
        }
    }
}
