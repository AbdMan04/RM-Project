package com.rms.web;

import com.mysql.cj.jdbc.AbandonedConnectionCleanupThread;
import com.rms.config.AppConfig;
import com.rms.db.Db;
import com.rms.service.ImageStorageService;
import com.rms.service.MaintenanceService;
import com.rms.service.ReservationService;
import com.rms.service.SettingsService;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

import java.sql.Driver;
import java.sql.DriverManager;
import java.util.Enumeration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Application start-up / shut-down: creates the connection pool and the image
 * store, and runs the background jobs every minute (auto-complete finished
 * reservations, expire unreviewed requests, start/finish maintenance windows).
 */
@WebListener
public class AppContextListener implements ServletContextListener {

    public static final String IMAGE_STORAGE = "imageStorage";
    public static final String SYSTEM_NAME = "systemName";

    private ScheduledExecutorService scheduler;

    @Override
    public void contextInitialized(ServletContextEvent event) {
        ServletContext context = event.getServletContext();
        AppConfig config = AppConfig.load();
        Db.init(config.dbUrl(), config.dbUsername(), config.dbPassword(), config.dbPoolSize());
        ImageStorageService images = new ImageStorageService(config.uploadDir());
        context.setAttribute(IMAGE_STORAGE, images);
        context.log("RMS: images are stored in " + images.getDirectory().toAbsolutePath());
        refreshSystemName(context);

        ReservationService reservations = new ReservationService();
        MaintenanceService maintenance = new MaintenanceService();
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "rms-background-jobs");
            t.setDaemon(true);
            return t;
        });
        scheduler.scheduleWithFixedDelay(() -> {
            try {
                int completed = reservations.completeFinished();
                int expired = reservations.expireStalePending();
                int windows = maintenance.applyScheduledTransitions();
                if (completed + expired + windows > 0) {
                    context.log("RMS jobs: " + completed + " reservation(s) completed, " + expired
                            + " request(s) expired, " + windows + " maintenance window(s) updated");
                }
            } catch (RuntimeException e) {
                context.log("RMS background job failed", e);
            }
        }, 5, 60, TimeUnit.SECONDS);
    }

    /** Puts the configurable system name in application scope for the layout. */
    public static void refreshSystemName(ServletContext context) {
        try {
            context.setAttribute(SYSTEM_NAME, new SettingsService().get(SettingsService.SYSTEM_NAME));
        } catch (RuntimeException e) {
            context.setAttribute(SYSTEM_NAME, "UniReserve");
            context.log("RMS: could not read settings - is the database running?", e);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        if (scheduler != null) {
            scheduler.shutdownNow();
        }
        Db.shutdown();
        // avoid "memory leak" warnings from Tomcat when the app is redeployed
        AbandonedConnectionCleanupThread.checkedShutdown();
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        Enumeration<Driver> drivers = DriverManager.getDrivers();
        while (drivers.hasMoreElements()) {
            Driver driver = drivers.nextElement();
            if (driver.getClass().getClassLoader() == loader) {
                try {
                    DriverManager.deregisterDriver(driver);
                } catch (Exception ignored) {
                    // best effort
                }
            }
        }
    }
}
