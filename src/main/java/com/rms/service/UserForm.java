package com.rms.service;

/**
 * Values of the administrator "create / edit user" form.
 * {@code password} may be empty when editing (keeps the current password).
 */
public record UserForm(String fullName, String email, String universityId, Integer facultyId,
                       Integer departmentId, String role, String password) {
}
