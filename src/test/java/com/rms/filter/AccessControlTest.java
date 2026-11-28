package com.rms.filter;

import com.rms.model.Role;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Demonstrates role-based access control on URLs. */
@DisplayName("Role-based access control")
class AccessControlTest {

    @Test
    void publicPages() {
        assertTrue(AccessControl.isPublic("/login"));
        assertTrue(AccessControl.isPublic("/register"));
        assertTrue(AccessControl.isPublic("/assets/css/app.css"));
        assertTrue(AccessControl.isPublic("/webjars/bootstrap/5.3.3/css/bootstrap.min.css"));
        assertFalse(AccessControl.isPublic("/dashboard"));
        assertFalse(AccessControl.isPublic("/images/abc.png"));
    }

    @Test
    void adminPagesOnlyForSystemAdministrators() {
        assertTrue(AccessControl.isAllowed("/admin/users", Role.SYSTEM_ADMIN));
        assertFalse(AccessControl.isAllowed("/admin/users", Role.LAB_ADMIN));
        assertFalse(AccessControl.isAllowed("/admin/settings", Role.FACULTY));
        assertFalse(AccessControl.isAllowed("/admin", Role.STUDENT));
    }

    @Test
    void managementPagesForLabAndSystemAdministrators() {
        assertTrue(AccessControl.isAllowed("/manage/reservations", Role.LAB_ADMIN));
        assertTrue(AccessControl.isAllowed("/manage/resources/new", Role.SYSTEM_ADMIN));
        assertFalse(AccessControl.isAllowed("/manage/resources", Role.STUDENT));
        assertFalse(AccessControl.isAllowed("/manage/statistics", Role.FACULTY));
    }

    @Test
    void reservationPagesForStudentsAndFaculty() {
        assertTrue(AccessControl.isAllowed("/reservations", Role.STUDENT));
        assertTrue(AccessControl.isAllowed("/reservations/create", Role.FACULTY));
        assertFalse(AccessControl.isAllowed("/reservations", Role.LAB_ADMIN));
    }

    @Test
    void sharedPagesForEveryRole() {
        for (Role role : Role.values()) {
            assertTrue(AccessControl.isAllowed("/dashboard", role));
            assertTrue(AccessControl.isAllowed("/resources/view", role));
            assertTrue(AccessControl.isAllowed("/profile", role));
        }
    }

    @Test
    void prefixMatchingIsSegmentBased() {
        // "/administrator" is not "/admin"
        assertTrue(AccessControl.isAllowed("/administrator", Role.STUDENT));
        assertFalse(AccessControl.isAllowed("/admin/", Role.STUDENT));
    }
}
