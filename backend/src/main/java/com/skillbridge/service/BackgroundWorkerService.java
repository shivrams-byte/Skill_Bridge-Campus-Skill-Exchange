package com.skillbridge.service;

import com.skillbridge.dao.SessionDao;
import com.skillbridge.model.LearningSession;

import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Background Multithreading Service (Java Lab 8).
 * Periodically scans scheduled sessions to generate peer reminders and refresh campus sync metrics
 * using daemon worker threads and synchronized state updates.
 */
public class BackgroundWorkerService {
    private static final BackgroundWorkerService INSTANCE = new BackgroundWorkerService();

    private final SessionDao sessionDao = new SessionDao();
    private final Map<Integer, List<String>> remindersByUser = new ConcurrentHashMap<>();
    private ScheduledExecutorService scheduler;
    private ExecutorService syncExecutor;
    private volatile String lastSyncTimestamp = "Not run yet";
    private volatile int scheduledSessionCount = 0;

    private BackgroundWorkerService() {
    }

    public static BackgroundWorkerService getInstance() {
        return INSTANCE;
    }

    public synchronized void start() {
        if (scheduler != null && !scheduler.isShutdown()) {
            return;
        }
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "skillbridge-reminder-scheduler");
            t.setDaemon(true);
            return t;
        });
        syncExecutor = Executors.newFixedThreadPool(2, r -> {
            Thread t = new Thread(r, "skillbridge-sync-worker");
            t.setDaemon(true);
            return t;
        });

        // Initial async refresh and recurring 60-second reminder scan
        scheduler.scheduleAtFixedRate(this::dispatchReminderRefresh, 2, 60, TimeUnit.SECONDS);
    }

    public void dispatchReminderRefresh() {
        if (syncExecutor == null || syncExecutor.isShutdown()) {
            return;
        }
        syncExecutor.submit(this::refreshUpcomingReminders);
    }

    public synchronized void refreshUpcomingReminders() {
        try {
            List<LearningSession> upcoming = sessionDao.findScheduledSessions();
            Map<Integer, List<String>> fresh = new ConcurrentHashMap<>();
            for (LearningSession session : upcoming) {
                String mentorMsg = "Upcoming teaching session: " + session.getSkillName()
                        + " with " + session.getLearnerName() + " at " + session.getScheduledAt();
                String learnerMsg = "Upcoming learning session: " + session.getSkillName()
                        + " with " + session.getMentorName() + " at " + session.getScheduledAt();
                fresh.computeIfAbsent(session.getMentorId(), k -> new ArrayList<>()).add(mentorMsg);
                fresh.computeIfAbsent(session.getLearnerId(), k -> new ArrayList<>()).add(learnerMsg);
            }
            remindersByUser.clear();
            remindersByUser.putAll(fresh);
            scheduledSessionCount = upcoming.size();
            lastSyncTimestamp = Instant.now().toString();
        } catch (SQLException ignored) {
            // Keep prior snapshot if DB is resetting
        }
    }

    public List<String> getRemindersForUser(int userId) {
        return new ArrayList<>(remindersByUser.getOrDefault(userId, List.of()));
    }

    public String getLastSyncTimestamp() {
        return lastSyncTimestamp;
    }

    public int getScheduledSessionCount() {
        return scheduledSessionCount;
    }

    public synchronized void stop() {
        if (scheduler != null) {
            scheduler.shutdownNow();
            scheduler = null;
        }
        if (syncExecutor != null) {
            syncExecutor.shutdownNow();
            syncExecutor = null;
        }
    }
}
