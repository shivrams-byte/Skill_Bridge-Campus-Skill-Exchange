package com.skillbridge.servlet;

import com.skillbridge.exception.ResourceNotFoundException;
import com.skillbridge.model.CreditWallet;
import com.skillbridge.service.WalletService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Skill Minutes Wallet Servlet handling GET /api/wallet/{userId} (Module 5 & Lab 12).
 */
public class WalletServlet extends BaseJsonServlet {
    private final WalletService walletService = new WalletService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handleRequest(resp, () -> {
            int authUserId = requireAuthenticatedUserId(req);
            String[] segments = getPathSegments(req);
            int targetUserId;
            if (segments.length == 0) {
                targetUserId = authUserId;
            } else if (segments.length == 1) {
                targetUserId = parsePositiveId(segments[0], "user");
            } else {
                throw new ResourceNotFoundException("Invalid wallet path.");
            }
            CreditWallet wallet = walletService.getWallet(targetUserId, authUserId);
            writeOk(resp, HttpServletResponse.SC_OK, wallet, "Skill Minutes wallet loaded.");
        });
    }
}
