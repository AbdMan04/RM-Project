package com.rms.search;

import com.rms.factory.MapFieldSource;
import com.rms.model.ResourceStatus;
import com.rms.model.ResourceType;
import com.rms.model.Role;
import com.rms.model.SessionUser;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Demonstrates the Strategy pattern: interchangeable, combinable search strategies. */
@DisplayName("Strategy: resource search strategies")
class SearchStrategyTest {

    private static SearchQuery run(SearchStrategy strategy) {
        SearchQuery q = new SearchQuery();
        strategy.apply(q);
        return q;
    }

    @Test
    @DisplayName("all eight required strategies are interchangeable behind one interface")
    void strategiesAreInterchangeable() {
        LocalDate day = LocalDate.now().plusDays(1);
        List<SearchStrategy> strategies = List.of(
                new NameSearchStrategy("lab"),
                new TypeSearchStrategy(ResourceType.LABORATORY),
                new FacultyDepartmentSearchStrategy(1, null, "IT"),
                new LocationSearchStrategy("Building A"),
                new AvailabilitySearchStrategy(ResourceStatus.AVAILABLE),
                new DateTimeSearchStrategy(day, LocalTime.of(9, 0), LocalTime.of(10, 0)),
                new CapacitySearchStrategy(10),
                new EquipmentSpecificationSearchStrategy("GPU"));
        for (SearchStrategy s : strategies) {
            SearchQuery q = run(s);
            assertFalse(q.getConditions().isEmpty(), s.getClass().getSimpleName() + " adds a condition");
            assertFalse(s.describe().isBlank());
            q.getConditions().forEach(c -> assertFalse(c.contains("lab'") || c.contains("GPU"),
                    "values are parameters, never part of the SQL text"));
        }
    }

    @Test
    void nameStrategyUsesLikeWithEscapedWildcards() {
        SearchQuery q = run(new NameSearchStrategy("  50%_lab "));
        assertEquals(List.of("r.name LIKE ?"), q.getConditions());
        assertEquals(List.of("%50\\%\\_lab%"), q.getParameters());
    }

    @Test
    void typeAndAvailabilityStrategies() {
        assertEquals(List.of("SCIENTIFIC_EQUIPMENT"), run(new TypeSearchStrategy(ResourceType.SCIENTIFIC_EQUIPMENT)).getParameters());
        assertEquals(List.of("UNAVAILABLE"), run(new AvailabilitySearchStrategy(ResourceStatus.UNAVAILABLE)).getParameters());
    }

    @Test
    void departmentTakesPrecedenceOverFaculty() {
        assertEquals(List.of("r.department_id = ?"), run(new FacultyDepartmentSearchStrategy(1, 6, "SE")).getConditions());
        assertEquals(List.of("d.faculty_id = ?"), run(new FacultyDepartmentSearchStrategy(3, null, "IT")).getConditions());
    }

    @Test
    void capacityAndSpecificationStrategies() {
        assertEquals(List.of(12), run(new CapacitySearchStrategy(12)).getParameters());
        SearchQuery spec = run(new EquipmentSpecificationSearchStrategy("MATLAB"));
        assertEquals(1, spec.getConditions().size());
        assertEquals(8, spec.getParameters().size(), "searches every specification column");
        assertTrue(spec.getParameters().stream().allMatch("%MATLAB%"::equals));
    }

    @Test
    @DisplayName("date-and-time strategy excludes booked slots and maintenance windows")
    void dateTimeStrategyChecksReservationsAndMaintenance() {
        LocalDate day = LocalDate.of(2030, 1, 15);
        SearchQuery q = run(new DateTimeSearchStrategy(day, LocalTime.of(9, 0), LocalTime.of(11, 0)));
        assertEquals(3, q.getConditions().size());
        assertTrue(q.getConditions().get(1).contains("reservations"));
        assertTrue(q.getConditions().get(2).contains("maintenance_schedules"));
        assertEquals(List.of(LocalTime.of(9, 0), LocalTime.of(11, 0),
                day, LocalTime.of(11, 0), LocalTime.of(9, 0),
                LocalDateTime.of(day, LocalTime.of(11, 0)), LocalDateTime.of(day, LocalTime.of(9, 0))), q.getParameters());
    }

    @Test
    @DisplayName("strategies combine with AND")
    void compositeCombinesStrategies() {
        CompositeSearchStrategy composite = new CompositeSearchStrategy()
                .add(new NameSearchStrategy("lab"))
                .add(new CapacitySearchStrategy(20));
        SearchQuery q = run(composite);
        assertEquals(" WHERE (r.name LIKE ?) AND (COALESCE(r.capacity, mr.seating_capacity, l.available_workstations, 0) >= ?)",
                q.whereClause());
        assertEquals(List.of("%lab%", 20), q.getParameters());
        assertTrue(composite.describe().contains(" AND "));
        assertEquals("", new SearchQuery().whereClause());
    }

    @Test
    @DisplayName("students only see resources they are authorized to access")
    void accessScopeDependsOnRole() {
        SessionUser student = new SessionUser(4, "S", "s@u.edu", Role.STUDENT, 6, "SE", 3);
        SessionUser faculty = new SessionUser(3, "F", "f@u.edu", Role.FACULTY, 6, "SE", 3);
        SessionUser labAdmin = new SessionUser(2, "L", "l@u.edu", Role.LAB_ADMIN, 6, "SE", 3);
        SessionUser sysAdmin = new SessionUser(1, "A", "a@u.edu", Role.SYSTEM_ADMIN, 6, "SE", 3);

        SearchQuery s = run(new AccessScopeStrategy(student));
        assertTrue(s.getConditions().contains("r.access_level = 'ALL_USERS'"));
        assertTrue(s.getConditions().contains("r.status <> 'INACTIVE'"));
        assertTrue(s.getConditions().stream().anyMatch(c -> c.contains("resource_authorizations")));
        assertEquals(List.of(6, 4), s.getParameters());

        SearchQuery f = run(new AccessScopeStrategy(faculty));
        assertFalse(f.getConditions().contains("r.access_level = 'ALL_USERS'"), "faculty may see faculty-only resources");
        assertEquals(List.of("r.department_id = ?"), run(new AccessScopeStrategy(labAdmin)).getConditions());
        assertTrue(run(new AccessScopeStrategy(sysAdmin)).getConditions().isEmpty());
    }

    @Test
    @DisplayName("search form values are parsed and validated")
    void criteriaParsing() {
        Map<String, String> p = new HashMap<>();
        p.put("q", " chemistry ");
        p.put("type", "LABORATORY");
        p.put("minCapacity", "abc");
        p.put("date", LocalDate.now().plusDays(2).toString());
        p.put("start", "10:00");
        SearchCriteria c = SearchCriteria.from(new MapFieldSource(p));
        assertEquals("chemistry", c.getName());
        assertEquals(ResourceType.LABORATORY, c.getType());
        assertNull(c.getMinCapacity());
        assertFalse(c.isDateTimeSearch(), "an incomplete date/time range is ignored");
        assertEquals(2, c.getErrors().size());

        p.put("minCapacity", "15");
        p.put("end", "09:00");
        SearchCriteria reversed = SearchCriteria.from(new MapFieldSource(p));
        assertEquals(15, reversed.getMinCapacity());
        assertTrue(reversed.getErrors().contains("The end time must be after the start time."));

        p.put("end", "12:00");
        SearchCriteria ok = SearchCriteria.from(new MapFieldSource(p));
        assertTrue(ok.isDateTimeSearch());
        assertTrue(ok.getErrors().isEmpty());
    }
}
