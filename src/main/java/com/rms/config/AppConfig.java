package com.rms.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Reads {@code app.properties} from the classpath. Every key can be overridden
 * with a JVM system property ({@code -Drms.db.password=...}) or an environment
 * variable ({@code RMS_DB_PASSWORD=...}).
 */
public final class AppConfig {

    private final Properties properties;

    private AppConfig(Properties properties) {
        this.properties = properties;
    }

    public static AppConfig load() {
        return load("app.properties");
    }

    public static AppConfig load(String resourceName) {
        Properties props = new Properties();
        try (InputStream in = AppConfig.class.getClassLoader().getResourceAsStream(resourceName)) {
            if (in == null) {
                throw new IllegalStateException("Configuration file not found on classpath: " + resourceName);
            }
            props.load(in);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + resourceName, e);
        }
        return new AppConfig(props);
    }

    public String get(String key, String defaultValue) {
        String sys = System.getProperty("rms." + key);
        if (sys != null && !sys.isBlank()) {
            return sys.trim();
        }
        String env = System.getenv("RMS_" + key.toUpperCase().replace('.', '_'));
        if (env != null && !env.isBlank()) {
            return env.trim();
        }
        String value = properties.getProperty(key);
        return (value == null || value.isBlank()) ? defaultValue : value.trim();
    }

    public int getInt(String key, int defaultValue) {
        try {
            return Integer.parseInt(get(key, String.valueOf(defaultValue)));
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public String dbUrl() {
        return get("db.url", "jdbc:mysql://localhost:3306/rms_db");
    }

    public String dbUsername() {
        return get("db.username", "rms_app");
    }

    public String dbPassword() {
        return get("db.password", "");
    }

    public int dbPoolSize() {
        return getInt("db.pool.size", 10);
    }

    public Path uploadDir() {
        String dir = get("upload.dir", null);
        if (dir == null) {
            return Paths.get(System.getProperty("user.home"), "rms-uploads");
        }
        return Paths.get(dir);
    }
}
