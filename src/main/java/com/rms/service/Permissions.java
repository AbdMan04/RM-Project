package com.rms.service;

import com.rms.exception.AccessDeniedException;
import com.rms.model.SessionUser;

/**
 * Object-level authorization rules shared by the services (URL-level role
 * checks are done by {@link com.rms.filter.AuthorizationFilter}).
 */
public final class Permissions {

    private Permissions() {
    }

    /** System admins manage everything; lab admins manage their own department only. */
    public static boolean canManageDepartment(SessionUser user, int departmentId) {
        return user.isSystemAdmin() || (user.isLabAdmin() && user.getDepartmentId() == departmentId);
    }

    public static void requireManage(SessionUser user, int departmentId) {
        if (!canManageDepartment(user, departmentId)) {
            throw new AccessDeniedException("You can only manage resources of your own department.");
        }
    }

    public static void requireAdmin(SessionUser user) {
        if (user == null || !user.isAdmin()) {
            throw new AccessDeniedException("Administrator access is required.");
        }
    }

    public static void requireSystemAdmin(SessionUser user) {
        if (user == null || !user.isSystemAdmin()) {
            throw new AccessDeniedException("System administrator access is required.");
        }
    }

    /** Department scope for admin lists: {@code null} (everything) for system admins. */
    public static Integer departmentScope(SessionUser admin) {
        return admin.isSystemAdmin() ? null : admin.getDepartmentId();
    }
}
