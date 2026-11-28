package com.rms.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Password hashing and input validation")
class SecurityHelpersTest {

    @Test
    @DisplayName("passwords are stored as salted BCrypt hashes")
    void passwordHashing() {
        String hash = PasswordHasher.hash("Secret123");
        assertNotEquals("Secret123", hash);
        assertTrue(hash.startsWith("$2a$"));
        assertTrue(PasswordHasher.verify("Secret123", hash));
        assertFalse(PasswordHasher.verify("secret123", hash));
        assertNotEquals(hash, PasswordHasher.hash("Secret123"), "a new salt every time");
        assertFalse(PasswordHasher.verify("Secret123", "not-a-hash"));
        assertFalse(PasswordHasher.verify(null, hash));
    }

    @Test
    void passwordPolicy() {
        List<String> errors = new ArrayList<>();
        Validator.checkPassword("short1", errors);
        Validator.checkPassword("onlyletters", errors);
        assertEquals(2, errors.size());
        errors.clear();
        Validator.checkPassword("Password@123", errors);
        assertTrue(errors.isEmpty());
    }

    @Test
    void emailNameAndUniversityId() {
        assertTrue(Validator.isValidEmail("omar.khalil@university.edu"));
        assertFalse(Validator.isValidEmail("omar@"));
        assertFalse(Validator.isValidEmail("<script>@x.com"));
        assertEquals("omar@university.edu", Validator.normalizeEmail("  Omar@University.EDU "));

        List<String> errors = new ArrayList<>();
        Validator.checkFullName("عمر خليل", errors);      // non-Latin names are valid
        Validator.checkFullName("Dr. Rana O'Neil-Saleh", errors);
        assertTrue(errors.isEmpty());
        Validator.checkFullName("<b>x</b>", errors);
        Validator.checkUniversityId("12", errors);
        Validator.checkUniversityId("2021'; DROP", errors);
        assertEquals(3, errors.size());
    }

    @Test
    void parsingHelpersReturnNullForBadInput() {
        assertNull(Validator.parseInt("12a"));
        assertNull(Validator.parseDate("2026-13-40"));
        assertNull(Validator.parseTime("25:00"));
        assertEquals(5, Validator.parseInt(" 5 "));
        assertNull(Validator.clean("   "));
    }

    @Test
    void jsonEscapingIsSafeInsideScriptTags() {
        assertEquals("\"\\u003c/script\\u003e \\\"x\\\"\"", Json.string("</script> \"x\""));
    }
}
