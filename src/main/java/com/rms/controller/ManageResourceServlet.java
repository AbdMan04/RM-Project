package com.rms.controller;

import com.rms.dao.ReservationFilter;
import com.rms.exception.NotFoundException;
import com.rms.exception.ValidationException;
import com.rms.model.AccessLevel;
import com.rms.model.Reservation;
import com.rms.model.ReservationStatus;
import com.rms.model.Resource;
import com.rms.model.ResourceStatus;
import com.rms.model.ResourceType;
import com.rms.model.SessionUser;
import com.rms.search.SearchCriteria;
import com.rms.service.ImageStorageService;
import com.rms.service.ImageUpload;
import com.rms.service.MaintenanceService;
import com.rms.service.OrganizationService;
import com.rms.service.ReservationService;
import com.rms.service.ResourceService;
import com.rms.util.Validator;
import com.rms.web.AppContextListener;
import com.rms.web.BaseServlet;
import com.rms.web.Flash;
import com.rms.web.RequestFieldSource;
import com.rms.web.ResourceFormMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Administrators: create (through the Factory Method), edit, delete, activate /
 * deactivate resources and view a resource's reservation history.
 * The 5 MB image limit is enforced in {@link ImageStorageService}; the servlet
 * limit is higher so a too-large file gets a friendly message instead of an error.
 */
@WebServlet("/manage/resources/*")
@MultipartConfig(fileSizeThreshold = 1024 * 1024, maxFileSize = 20L * 1024 * 1024, maxRequestSize = 25L * 1024 * 1024)
public class ManageResourceServlet extends BaseServlet {

    private final OrganizationService organizationService = new OrganizationService();
    private final ReservationService reservationService = new ReservationService();
    private final MaintenanceService maintenanceService = new MaintenanceService();
    private ResourceService resourceService;

    @Override
    public void init() {
        ImageStorageService images = (ImageStorageService) getServletContext().getAttribute(AppContextListener.IMAGE_STORAGE);
        resourceService = new ResourceService(images);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        switch (action(req)) {
            case "" -> list(req, resp);
            case "new" -> newForm(req, resp);
            case "edit" -> editForm(req, resp);
            case "history" -> history(req, resp);
            default -> throw new NotFoundException("Page not found.");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        switch (action(req)) {
            case "new" -> create(req, resp);
            case "edit" -> update(req, resp);
            case "delete" -> delete(req, resp);
            case "status" -> changeStatus(req, resp);
            default -> throw new NotFoundException("Page not found.");
        }
    }

    private void list(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser admin = currentUser(req);
        SearchCriteria criteria = SearchCriteria.from(new RequestFieldSource(req));
        req.setAttribute("criteria", criteria);
        req.setAttribute("resources", resourceService.listForAdmin(admin, criteria));
        req.setAttribute("types", ResourceType.values());
        req.setAttribute("statuses", ResourceStatus.values());
        req.setAttribute("manualStatuses", Arrays.stream(ResourceStatus.values()).filter(ResourceStatus::isManuallySettable).toList());
        req.setAttribute("faculties", organizationService.listFaculties());
        render(req, resp, "manage/resources");
    }

    private void newForm(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        ResourceType type = ResourceType.parse(req.getParameter("type"));
        if (type == null) {
            req.setAttribute("types", ResourceType.values());
            render(req, resp, "manage/resource-type");
            return;
        }
        SessionUser admin = currentUser(req);
        Map<String, String> form = new HashMap<>();
        form.put("open_time", "08:00");
        form.put("close_time", "17:00");
        form.put("status", ResourceStatus.AVAILABLE.name());
        form.put("access_level", AccessLevel.ALL_USERS.name());
        form.put("department_id", String.valueOf(admin.getDepartmentId()));
        form.put("faculty_id", String.valueOf(admin.getFacultyId()));
        showForm(req, resp, type, form, null);
    }

    private void editForm(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Resource resource = resourceService.getForAdmin(currentUser(req), idParam(req, "id"));
        showForm(req, resp, resource.getType(), ResourceFormMapper.toForm(resource), resource);
    }

    private void showForm(HttpServletRequest req, HttpServletResponse resp, ResourceType type, Map<String, String> form,
                          Resource existing) throws ServletException, IOException {
        req.setAttribute("type", type);
        req.setAttribute("form", form);
        req.setAttribute("resource", existing);
        req.setAttribute("faculties", organizationService.listFaculties());
        req.setAttribute("categories", organizationService.listCategories());
        req.setAttribute("accessLevels", AccessLevel.values());
        req.setAttribute("manualStatuses", Arrays.stream(ResourceStatus.values()).filter(ResourceStatus::isManuallySettable).toList());
        render(req, resp, "manage/resource-form");
    }

    private void create(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser admin = currentUser(req);
        ResourceType type = ResourceType.parse(req.getParameter("type"));
        try {
            ImageUpload image = upload(req);
            Resource created = resourceService.create(admin, type, new RequestFieldSource(req), image);
            Flash.success(req, created.getType().getLabel() + " \"" + created.getName() + "\" has been created.");
            redirect(req, resp, "/resources/view?id=" + created.getId());
        } catch (ValidationException e) {
            if (type == null) {
                Flash.errors(req, e.getErrors());
                redirect(req, resp, "/manage/resources/new");
                return;
            }
            req.setAttribute("errors", e.getErrors());
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            showForm(req, resp, type, RequestFieldSource.asMap(req), null);
        }
    }

    private void update(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser admin = currentUser(req);
        int id = idParam(req, "id");
        try {
            ImageUpload image = upload(req);
            boolean removeImage = req.getParameter("remove_image") != null;
            Resource updated = resourceService.update(admin, id, new RequestFieldSource(req), image, removeImage);
            Flash.success(req, "\"" + updated.getName() + "\" has been updated.");
            redirect(req, resp, "/resources/view?id=" + id);
        } catch (ValidationException e) {
            Resource existing = resourceService.getForAdmin(admin, id);
            req.setAttribute("errors", e.getErrors());
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            showForm(req, resp, existing.getType(), RequestFieldSource.asMap(req), existing);
        }
    }

    private void delete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            resourceService.delete(currentUser(req), idParam(req, "id"));
            Flash.success(req, "The resource has been deleted.");
            redirect(req, resp, "/manage/resources");
        } catch (ValidationException e) {
            Flash.errors(req, e.getErrors());
            redirectBack(req, resp, "/manage/resources");
        }
    }

    private void changeStatus(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            ResourceStatus status = Validator.parseEnum(ResourceStatus.class, req.getParameter("status"));
            resourceService.changeStatus(currentUser(req), idParam(req, "id"), status);
            Flash.success(req, "The status has been changed to \"" + status.getLabel() + "\".");
        } catch (ValidationException e) {
            Flash.errors(req, e.getErrors());
        }
        redirectBack(req, resp, "/manage/resources");
    }

    /** Reservation history and utilization summary of one resource. */
    private void history(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser admin = currentUser(req);
        Resource resource = resourceService.getForAdmin(admin, idParam(req, "id"));
        List<Reservation> reservations = reservationService.listForAdmin(admin,
                new ReservationFilter().setResourceId(resource.getId()));
        Map<ReservationStatus, Long> counts = new EnumMap<>(ReservationStatus.class);
        for (ReservationStatus s : ReservationStatus.values()) {
            counts.put(s, reservations.stream().filter(r -> r.getStatus() == s).count());
        }
        double bookedHours = reservations.stream()
                .filter(r -> r.getStatus() == ReservationStatus.APPROVED || r.getStatus() == ReservationStatus.COMPLETED)
                .mapToDouble(Reservation::getDurationHours).sum();
        req.setAttribute("resource", resource);
        req.setAttribute("reservations", reservations);
        req.setAttribute("counts", counts);
        req.setAttribute("bookedHours", bookedHours);
        req.setAttribute("maintenance", maintenanceService.forResource(resource.getId()));
        render(req, resp, "manage/resource-history");
    }

    private ImageUpload upload(HttpServletRequest req) throws IOException, ServletException {
        String contentType = req.getContentType();
        if (contentType == null || !contentType.toLowerCase().startsWith("multipart/")) {
            return null; // a plain form post carries no file
        }
        Part part;
        try {
            part = req.getPart("image");
        } catch (IllegalStateException e) {
            throw new ValidationException("The image is too large. The maximum size is 5 MB.");
        }
        if (part == null || part.getSize() == 0 || part.getSubmittedFileName() == null
                || part.getSubmittedFileName().isBlank()) {
            return null;
        }
        return new ImageUpload(part.getSubmittedFileName(), part.getContentType(), part.getSize(), part.getInputStream());
    }
}
