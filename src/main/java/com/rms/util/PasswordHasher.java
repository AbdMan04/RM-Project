package com.rms.util;

import org.mindrot.jbcrypt.BCrypt;

/**
 * Password hashing with BCrypt (salted, deliberately slow). Only the hash is
 * stored; the plain password is never saved or logged.
 */
public final class PasswordHasher {

    private static final int COST = 10;
    /** Used to spend the same time when an e-mail does not exist (prevents user enumeration by timing). */
    private static final String DUMMY_HASH = BCrypt.hashpw("not-a-real-password", BCrypt.gensalt(COST));

    private PasswordHasher() {
    }

    public static String hash(String plainPassword) {
        return BCrypt.hashpw(plainPassword, BCrypt.gensalt(COST));
    }

    public static boolean verify(String plainPassword, String hash) {
        if (plainPassword == null || hash == null) {
            return false;
        }
        try {
            return BCrypt.checkpw(plainPassword, hash);
        } catch (IllegalArgumentException e) {
            return false; // malformed hash
        }
    }

    public static void simulateVerify(String plainPassword) {
        verify(plainPassword == null ? "" : plainPassword, DUMMY_HASH);
    }
}
