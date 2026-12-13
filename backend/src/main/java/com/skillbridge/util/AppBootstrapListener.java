package com.skillbridge.util;

import com.skillbridge.service.BackgroundWorkerService;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;

/**
 * Initializes the SQLite schema, seeds demo campus data if empty, and manages background worker threads.
 */
public class AppBootstrapListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        try {
            DatabaseSeeder.seedIfEmpty();
            BackgroundWorkerService.getInstance().start();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to bootstrap SkillBridge backend", ex);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        BackgroundWorkerService.getInstance().stop();
    }
}
