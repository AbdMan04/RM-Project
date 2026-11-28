package com.rms;

import com.rms.config.AppConfig;
import com.rms.db.Db;
import com.rms.model.Role;
import com.rms.model.SessionUser;
import com.rms.service.SettingsService;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Test database helper. Connects to {@code rms_test} (see test-db.properties),
 * rebuilds it from {@code database/schema.sql} and loads {@code test-seed.sql}.
 * When MySQL is not reachable, database tests are skipped instead of failing.
 */
public final class TestDatabase {

    public static final SessionUser SYSTEM_ADMIN = new SessionUser(1, "Sys Admin", "admin@university.edu", Role.SYSTEM_ADMIN, 1, "Software Engineering", 1);
    public static final SessionUser LAB_ADMIN = new SessionUser(2, "Lab Admin", "lab@university.edu", Role.LAB_ADMIN, 1, "Software Engineering", 1);
    public static final SessionUser FACULTY = new SessionUser(3, "Dr Faculty", "faculty@university.edu", Role.FACULTY, 1, "Software Engineering", 1);
    public static final SessionUser STUDENT = new SessionUser(4, "Student One", "student1@university.edu", Role.STUDENT, 1, "Software Engineering", 1);
    public static final SessionUser STUDENT_OTHER_DEPT = new SessionUser(5, "Student Two", "student2@university.edu", Role.STUDENT, 2, "Computer Science", 1);

    private static Boolean available;

    private TestDatabase() {
    }

    /** Skips the calling test when the test database cannot be reached. */
    public static synchronized void requireDatabase() {
        if (available == null) {
            try {
                AppConfig config = AppConfig.load("test-db.properties");
                Db.init(config.dbUrl(), config.dbUsername(), config.dbPassword(), config.dbPoolSize());
                Db.withConnection(c -> c.isValid(2));
                available = true;
            } catch (RuntimeException e) {
                System.err.println("[tests] MySQL test database not available - database tests skipped: " + e.getMessage());
                available = false;
            }
        }
        assumeTrue(available, "MySQL test database (rms_test) is not available");
    }

    /** Drops and recreates every table, then loads the test seed data. */
    public static void reset() {
        requireDatabase();
        String schema = read(Path.of("database", "schema.sql"));
        String seed = readResource("test-seed.sql");
        Db.withConnection(c -> {
            runScript(c, schema);
            runScript(c, seed);
            return null;
        });
        SettingsService.invalidateCache();
    }

    /** Adds students in department 1 and returns them as session users (for concurrency tests). */
    public static SessionUser[] createStudents(int count) {
        SessionUser[] users = new SessionUser[count];
        Db.withConnection(c -> {
            String sql = "INSERT INTO users (full_name, email, password_hash, university_id, department_id, role)"
                    + " VALUES (?, ?, 'x', ?, 1, 'STUDENT')";
            for (int i = 0; i < count; i++) {
                try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, "Load Student " + i);
                    ps.setString(2, "load" + i + "@university.edu");
                    ps.setString(3, "LOAD" + (1000 + i));
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        users[i] = new SessionUser(keys.getInt(1), "Load Student " + i, "load" + i + "@university.edu",
                                Role.STUDENT, 1, "Software Engineering", 1);
                    }
                }
            }
            return null;
        });
        return users;
    }

    public static int count(String sql, Object... params) {
        return Db.withConnection(c -> {
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                for (int i = 0; i < params.length; i++) {
                    ps.setObject(i + 1, params[i]);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    return rs.getInt(1);
                }
            }
        });
    }

    public static void execute(String sql, Object... params) {
        Db.withConnection(c -> {
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                for (int i = 0; i < params.length; i++) {
                    ps.setObject(i + 1, params[i]);
                }
                return ps.executeUpdate();
            }
        });
    }

    private static void runScript(Connection c, String script) throws SQLException {
        StringBuilder cleaned = new StringBuilder();
        for (String line : script.split("\\R")) {
            if (!line.trim().startsWith("--")) {
                cleaned.append(line).append('\n');
            }
        }
        try (Statement st = c.createStatement()) {
            for (String statement : cleaned.toString().split(";\\s*\\n")) {
                if (!statement.isBlank()) {
                    st.execute(statement);
                }
            }
        }
    }

    private static String read(Path path) {
        try {
            return Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String readResource(String name) {
        try (InputStream in = TestDatabase.class.getClassLoader().getResourceAsStream(name)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
