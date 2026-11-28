package com.rms.filter;

import com.rms.model.Role;

import java.util.Set;

/**
 * URL-level role-based access control rules.
 *
 * <pre>
 *  /login, /register, /assets/**, /webjars/**   public
 *  /admin/**                                     System administrator
 *  /manage/**                                    Laboratory or system administrator
 *  /reservations/**                              Student or faculty member
 *  everything else                               any signed-in user
 * </pre>
 */
public final class AccessControl {

    private static final Set<String> PUBLIC_PATHS = Set.of("", "/", "/login", "/register", "/favicon.ico");

    private AccessControl() {
    }

    public static boolean isPublic(String path) {
        return PUBLIC_PATHS.contains(path) || isStatic(path);
    }

    public static boolean isStatic(String path) {
        return path.startsWith("/assets/") || path.startsWith("/webjars/");
    }

    public static boolean isAllowed(String path, Role role) {
        if (under(path, "/admin")) {
            return role == Role.SYSTEM_ADMIN;
        }
        if (under(path, "/manage")) {
            return role == Role.LAB_ADMIN || role == Role.SYSTEM_ADMIN;
        }
        if (under(path, "/reservations")) {
            return role.canReserve();
        }
        return true;
    }

    private static boolean under(String path, String prefix) {
        return path.equals(prefix) || path.startsWith(prefix + "/");
    }
}
