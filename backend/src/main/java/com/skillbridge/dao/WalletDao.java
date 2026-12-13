package com.skillbridge.dao;

import com.skillbridge.exception.ResourceNotFoundException;
import com.skillbridge.model.CreditTransaction;
import com.skillbridge.model.CreditWallet;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC DAO for reading Skill Minutes wallets and immutable ledger history (Lab 11).
 */
public class WalletDao {

    public CreditWallet getWalletWithHistory(int userId) throws SQLException, ResourceNotFoundException {
        CreditWallet wallet = null;
        String walletSql = "SELECT user_id, balance, total_earned, total_spent, updated_at "
                + "FROM credit_wallets WHERE user_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(walletSql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    wallet = new CreditWallet(
                            rs.getInt("user_id"),
                            rs.getInt("balance"),
                            rs.getInt("total_earned"),
                            rs.getInt("total_spent"),
                            rs.getString("updated_at")
                    );
                }
            }
        }
        if (wallet == null) {
            throw new ResourceNotFoundException("Skill Wallet not found for user id " + userId);
        }
        wallet.setTransactions(getTransactionsForUser(userId));
        return wallet;
    }

    public List<CreditTransaction> getTransactionsForUser(int userId) throws SQLException {
        String sql = "SELECT id, user_id, session_id, event_key, tx_type, amount, balance_after, description, created_at "
                + "FROM credit_transactions WHERE user_id = ? ORDER BY id DESC";
        List<CreditTransaction> items = new ArrayList<>();
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    CreditTransaction tx = new CreditTransaction();
                    tx.setId(rs.getInt("id"));
                    tx.setUserId(rs.getInt("user_id"));
                    int sessionId = rs.getInt("session_id");
                    tx.setSessionId(rs.wasNull() ? null : sessionId);
                    tx.setEventKey(rs.getString("event_key"));
                    tx.setTxType(rs.getString("tx_type"));
                    tx.setAmount(rs.getInt("amount"));
                    tx.setBalanceAfter(rs.getInt("balance_after"));
                    tx.setDescription(rs.getString("description"));
                    tx.setCreatedAt(rs.getString("created_at"));
                    items.add(tx);
                }
            }
        }
        return items;
    }
}
