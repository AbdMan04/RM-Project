package com.rms.controller;

import com.rms.exception.NotFoundException;
import com.rms.model.ReservationPurpose;
import com.rms.model.Resource;
import com.rms.model.ResourceStatus;
import com.rms.model.ResourceType;
import com.rms.model.SessionUser;
import com.rms.search.CompositeSearchStrategy;
import com.rms.search.ResourceSearchService;
import com.rms.search.SearchCriteria;
import com.rms.service.MaintenanceService;
import com.rms.service.OrganizationService;
import com.rms.service.Permissions;
import com.rms.service.ReservationService;
import com.rms.service.SettingsService;
import com.rms.util.Formats;
import com.rms.util.Validator;
import com.rms.web.BaseServlet;
import com.rms.web.RequestFieldSource;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

/**
 * Browse / search resources (Strategy pattern) and view one resource with its
 * booking form. Every user only sees the resources they may access.
 */
@WebServlet("/resources/*")
public class ResourceServlet extends BaseServlet {

    private final ResourceSearchService searchService = new ResourceSearchService();
    private final OrganizationService organizationService = new OrganizationService();
    private final ReservationService reservationService = new ReservationService();
    private final MaintenanceService maintenanceService = new MaintenanceService();
    private final SettingsService settings = new SettingsService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        switch (action(req)) {
            case "" -> search(req, resp);
            case "view" -> view(req, resp);
            default -> throw new NotFoundException("Page not found.");
        }
    }

    private void search(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser user = currentUser(req);
        SearchCriteria criteria = SearchCriteria.from(new RequestFieldSource(req));
        CompositeSearchStrategy strategy = searchService.buildStrategy(criteria, user);

        req.setAttribute("criteria", criteria);
        req.setAttribute("today", LocalDate.now());
        req.setAttribute("resources", searchService.search(strategy));
        req.setAttribute("activeFilters", searchService.describeFilters(strategy));
        req.setAttribute("faculties", organizationService.listFaculties());
        req.setAttribute("types", ResourceType.values());
        req.setAttribute("statuses", user.isAdmin()
                ? Arrays.asList(ResourceStatus.values())
                : List.of(ResourceStatus.AVAILABLE, ResourceStatus.UNAVAILABLE, ResourceStatus.UNDER_MAINTENANCE));
        render(req, resp, "resources/search");
    }

    private void view(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser user = currentUser(req);
        int id = idParam(req, "id");
        Resource resource = searchService.findVisible(id, user)
                .orElseThrow(() -> new NotFoundException("Resource not found."));

        LocalDate date = Validator.parseDate(req.getParameter("date"));
        if (date == null || date.isBefore(LocalDate.now())) {
            date = LocalDate.now();
        }
        req.setAttribute("resource", resource);
        req.setAttribute("selectedDate", date);
        req.setAttribute("selectedDateLabel", Formats.date(date));
        req.setAttribute("today", LocalDate.now());
        req.setAttribute("maxDate", LocalDate.now().plusDays(settings.getInt(SettingsService.MAX_ADVANCE_DAYS)));
        req.setAttribute("maxHours", settings.getInt(SettingsService.MAX_RESERVATION_HOURS));
        req.setAttribute("takenSlots", reservationService.takenSlots(id, date));
        req.setAttribute("maintenance", maintenanceService.upcomingForResource(id));
        req.setAttribute("purposes", ReservationPurpose.forRole(user.getRole()));
        req.setAttribute("canManage", user.isAdmin() && Permissions.canManageDepartment(user, resource.getDepartmentId()));
        req.setAttribute("manualStatuses", Arrays.stream(ResourceStatus.values())
                .filter(ResourceStatus::isManuallySettable).toList());
        render(req, resp, "resources/detail");
    }
}
