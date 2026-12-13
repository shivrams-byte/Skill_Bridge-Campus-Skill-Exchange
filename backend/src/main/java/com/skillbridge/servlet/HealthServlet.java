package com.skillbridge.servlet;

import com.skillbridge.dao.UserDao;
import com.skillbridge.service.BackgroundWorkerService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Health check servlet reporting backend status and background worker sync status (Lab 12).
 */
public class HealthServlet extends BaseJsonServlet {
    private final UserDao userDao = new UserDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        handleRequest(resp, () -> {
            Map<String, Object> status = new LinkedHashMap<>();
            status.put("service", "SkillBridge Campus API");
            status.put("status", "UP");
            status.put("registeredStudents", userDao.countUsers());
            status.put("scheduledSessionsTracked",
                    BackgroundWorkerService.getInstance().getScheduledSessionCount());
            status.put("lastBackgroundSync",
                    BackgroundWorkerService.getInstance().getLastSyncTimestamp());
            writeOk(resp, HttpServletResponse.SC_OK, status, "SkillBridge backend is running.");
        });
    }
}
