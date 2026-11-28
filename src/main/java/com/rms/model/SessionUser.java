package com.rms.model;

import java.io.Serializable;

/**
 * The authenticated user as kept in the {@code HttpSession} (attribute
 * {@code currentUser}). Holds identity and role only - never the password hash.
 */
public class SessionUser implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String SESSION_KEY = "currentUser";

    private final int id;
    private final String fullName;
    private final String email;
    private final Role role;
    private final int departmentId;
    private final String departmentName;
    private final int facultyId;

    public SessionUser(int id, String fullName, String email, Role role,
                       int departmentId, String departmentName, int facultyId) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.departmentId = departmentId;
        this.departmentName = departmentName;
        this.facultyId = facultyId;
    }

    public static SessionUser from(User user) {
        return new SessionUser(user.getId(), user.getFullName(), user.getEmail(), user.getRole(),
                user.getDepartmentId(), user.getDepartmentName(), user.getFacultyId());
    }

    public int getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getFirstName() {
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length > 1 && parts[0].endsWith(".")) {
            return parts[1]; // "Dr. Rana Saleh" -> "Rana"
        }
        return parts[0];
    }

    public String getInitials() {
        String[] parts = fullName.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (!p.endsWith(".") && sb.length() < 2) {
                sb.append(Character.toUpperCase(p.charAt(0)));
            }
        }
        return sb.toString();
    }

    public String getEmail() {
        return email;
    }

    public Role getRole() {
        return role;
    }

    public int getDepartmentId() {
        return departmentId;
    }

    public String getDepartmentName() {
        return departmentName;
    }

    public int getFacultyId() {
        return facultyId;
    }

    public boolean isStudent() {
        return role == Role.STUDENT;
    }

    public boolean isFaculty() {
        return role == Role.FACULTY;
    }

    public boolean isLabAdmin() {
        return role == Role.LAB_ADMIN;
    }

    public boolean isSystemAdmin() {
        return role == Role.SYSTEM_ADMIN;
    }

    public boolean isAdmin() {
        return role.isAdmin();
    }

    public boolean isCanReserve() {
        return role.canReserve();
    }
}
