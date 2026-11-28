package com.rms.db;

import com.rms.TestDatabase;
import com.rms.exception.AuthenticationException;
import com.rms.exception.ValidationException;
import com.rms.model.Resource;
import com.rms.model.ResourceType;
import com.rms.model.Role;
import com.rms.model.SessionUser;
import com.rms.model.User;
import com.rms.search.ResourceSearchService;
import com.rms.search.SearchCriteria;
import com.rms.service.AuthService;
import com.rms.service.AuthorizationService;
import com.rms.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Database: registration, login, role-based visibility and search")
class AuthAndAccessDbTest {

    private final AuthService authService = new AuthService();
    private final UserService userService = new UserService();
    private final ResourceSearchService searchService = new ResourceSearchService();

    @BeforeEach
    void resetDatabase() {
        TestDatabase.reset();
    }

    // -------------------------------------------------------- registration/login

    @Test
    @DisplayName("a student can register and then log in")
    void registerAndLogin() {
        User created = authService.register("Lara Haddad", "Lara.Haddad@University.edu", "Secret123", "Secret123",
                1, 1, "20260099", "STUDENT");
        assertTrue(created.getId() > 0);
        assertEquals("lara.haddad@university.edu", created.getEmail(), "e-mail is normalised");
        assertEquals(Role.STUDENT, created.getRole());
        assertNotEquals("Secret123", created.getPasswordHash(), "password is never stored in plain text");

        User logged = authService.authenticate("lara.haddad@university.edu", "Secret123");
        assertEquals(created.getId(), logged.getId());
        assertEquals("Faculty of IT", logged.getFacultyName());
    }

    @Test
    void registrationIsValidated() {
        ValidationException ex = assertThrows(ValidationException.class, () -> authService.register(
                "X", "someone@gmail.com", "short", "different", 1, 2_000, "1", "SYSTEM_ADMIN"));
        List<String> errors = ex.getErrors();
        assertTrue(errors.stream().anyMatch(e -> e.contains("@university.edu")), "university e-mail domain enforced");
        assertTrue(errors.stream().anyMatch(e -> e.contains("Password must be")));
        assertTrue(errors.contains("The two passwords do not match."));
        assertTrue(errors.contains("Choose whether you are a student or a faculty member."), "cannot self-register as admin");
        assertTrue(errors.contains("The selected department does not exist."));
    }

    @Test
    void duplicateEmailOrUniversityIdIsRejected() {
        ValidationException ex = assertThrows(ValidationException.class, () -> authService.register(
                "Another Student", "student1@university.edu", "Secret123", "Secret123", 1, 1, "S0002", "STUDENT"));
        assertTrue(ex.getErrors().contains("An account with this e-mail already exists."));
        assertTrue(ex.getErrors().contains("An account with this university ID already exists."));
    }

    @Test
    void wrongPasswordAndBlockedAccountCannotLogIn() {
        assertThrows(AuthenticationException.class, () -> authService.authenticate("student1@university.edu", "wrong-pass1"));
        assertThrows(AuthenticationException.class, () -> authService.authenticate("nobody@university.edu", "Password@123"));
        AuthenticationException blocked = assertThrows(AuthenticationException.class,
                () -> authService.authenticate("blocked@university.edu", "Password@123"));
        assertTrue(blocked.getMessage().contains("blocked"));
    }

    @Test
    @DisplayName("the system admin can block and unblock accounts, but not their own")
    void blockAndUnblock() {
        userService.setBlocked(TestDatabase.SYSTEM_ADMIN, 4, true);
        assertThrows(AuthenticationException.class, () -> authService.authenticate("student1@university.edu", "Password@123"));
        userService.setBlocked(TestDatabase.SYSTEM_ADMIN, 4, false);
        assertEquals(4, authService.authenticate("student1@university.edu", "Password@123").getId());
        assertThrows(ValidationException.class, () -> userService.setBlocked(TestDatabase.SYSTEM_ADMIN, 1, true));
        assertThrows(ValidationException.class, () -> userService.delete(TestDatabase.SYSTEM_ADMIN, 1));
    }

    // ---------------------------------------------------- role-based visibility

    private Set<Integer> visibleIds(SessionUser user) {
        return searchService.search(new SearchCriteria(), user).stream().map(Resource::getId).collect(Collectors.toSet());
    }

    @Test
    @DisplayName("students only see resources they are authorized to access")
    void studentVisibility() {
        // 1 open lab: visible | 2 faculty-only | 3 needs training | 4 other department only | 5 inactive
        assertEquals(Set.of(1), visibleIds(TestDatabase.STUDENT));
        assertEquals(Set.of(1, 4), visibleIds(TestDatabase.STUDENT_OTHER_DEPT));
        assertEquals(Set.of(1, 2, 3), visibleIds(TestDatabase.FACULTY));
        assertEquals(Set.of(1, 2, 3, 5), visibleIds(TestDatabase.LAB_ADMIN), "lab admin: own department, all statuses");
        assertEquals(Set.of(1, 2, 3, 4, 5), visibleIds(TestDatabase.SYSTEM_ADMIN));
    }

    @Test
    @DisplayName("a training authorization makes restricted equipment visible to that student")
    void authorizationGrantsVisibility() {
        AuthorizationService authorizations = new AuthorizationService();
        authorizations.grant(TestDatabase.LAB_ADMIN, 3, "S0001");
        assertEquals(Set.of(1, 3), visibleIds(TestDatabase.STUDENT));
        authorizations.revoke(TestDatabase.LAB_ADMIN, 3, 4);
        assertEquals(Set.of(1), visibleIds(TestDatabase.STUDENT));
    }

    @Test
    @DisplayName("search strategies can be combined")
    void combinedSearch() {
        SearchCriteria criteria = new SearchCriteria();
        criteria.setType(ResourceType.COMPUTER_WORKSTATION);
        criteria.setSpecification("rtx");
        assertEquals(List.of(2), ids(criteria, TestDatabase.FACULTY));
        assertEquals(List.of(), ids(criteria, TestDatabase.STUDENT), "access scope still applies");

        SearchCriteria capacity = new SearchCriteria();
        capacity.setMinCapacity(20);
        capacity.setLocation("building a");
        assertEquals(List.of(1), ids(capacity, TestDatabase.FACULTY));

        SearchCriteria byDepartment = new SearchCriteria();
        byDepartment.setDepartmentId(2);
        assertEquals(List.of(4), ids(byDepartment, TestDatabase.SYSTEM_ADMIN));

        SearchCriteria byName = new SearchCriteria();
        byName.setName("lab");
        assertFalse(ids(byName, TestDatabase.SYSTEM_ADMIN).contains(2));
    }

    private List<Integer> ids(SearchCriteria criteria, SessionUser user) {
        return searchService.search(criteria, user).stream().map(Resource::getId).toList();
    }
}
