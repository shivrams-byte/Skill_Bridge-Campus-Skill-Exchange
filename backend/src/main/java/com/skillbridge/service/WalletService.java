package com.skillbridge.service;

import com.skillbridge.dao.WalletDao;
import com.skillbridge.exception.AuthorizationException;
import com.skillbridge.exception.ResourceNotFoundException;
import com.skillbridge.model.CreditWallet;

import java.sql.SQLException;

/**
 * Provides Skill Minutes wallet balances and transaction history (Module 5).
 */
public class WalletService {
    private final WalletDao walletDao = new WalletDao();

    public CreditWallet getWallet(int targetUserId, int authenticatedUserId)
            throws AuthorizationException, ResourceNotFoundException, SQLException {
        if (targetUserId != authenticatedUserId) {
            throw new AuthorizationException("You can only view your own Skill Minutes wallet.");
        }
        return walletDao.getWalletWithHistory(targetUserId);
    }
}
