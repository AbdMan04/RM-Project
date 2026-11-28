package com.rms.controller;

import com.rms.exception.NotFoundException;
import com.rms.exception.ValidationException;
import com.rms.model.SessionUser;
import com.rms.search.SearchCriteria;
import com.rms.service.ImageStorageService;
import com.rms.service.MaintenanceService;
import com.rms.service.ResourceService;
import com.rms.util.Formats;
import com.rms.util.Validator;
import com.rms.web.AppContextListener;
import com.rms.web.BaseServlet;
import com.rms.web.Flash;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDateTime;

/** Administrators: schedule, finish and cancel maintenance windows. */
@WebServlet("/manage/maintenance/*")
public class MaintenanceServlet extends BaseServlet {

    private final MaintenanceService maintenanceService = new MaintenanceService();
    private ResourceService resourceService;

    @Override
    public void init() {
        resourceService = new ResourceService(
                (ImageStorageService) getServletContext().getAttribute(AppContextListener.IMAGE_STORAGE));
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!action(req).isEmpty()) {
            throw new NotFoundException("Page not found.");
        }
        SessionUser admin = currentUser(req);
        LocalDateTime defaultStart = LocalDateTime.now().plusDays(1).withHour(8).withMinute(0).withSecond(0).withNano(0);
        req.setAttribute("windows", maintenanceService.listForAdmin(admin));
        req.setAttribute("resources", resourceService.listForAdmin(admin, new SearchCriteria()));
        req.setAttribute("selectedResourceId", intParam(req, "resourceId"));
        req.setAttribute("defaultStart", Formats.INPUT_DATE_TIME.format(defaultStart));
        req.setAttribute("defaultEnd", Formats.INPUT_DATE_TIME.format(defaultStart.withHour(12)));
        req.setAttribute("minStart", Formats.INPUT_DATE_TIME.format(LocalDateTime.now()));
        render(req, resp, "manage/maintenance");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser admin = currentUser(req);
        try {
            switch (action(req)) {
                case "schedule" -> {
                    MaintenanceService.ScheduleResult result = maintenanceService.schedule(admin, intParam(req, "resourceId"),
                            Validator.parseDateTime(req.getParameter("start")),
                            Validator.parseDateTime(req.getParameter("end")),
                            req.getParameter("description"));
                    Flash.success(req, "Maintenance has been scheduled. The resource cannot be reserved during that period.");
                    if (result.affectedReservations() > 0) {
                        Flash.warning(req, result.affectedReservations()
                                + " reservation(s) overlapping this period were cancelled. Their owners can see the reason.");
                    }
                }
                case "cancel" -> {
                    maintenanceService.cancel(admin, idParam(req, "id"));
                    Flash.success(req, "The maintenance window has been cancelled.");
                }
                case "complete" -> {
                    maintenanceService.complete(admin, idParam(req, "id"));
                    Flash.success(req, "The maintenance has been marked as completed.");
                }
                default -> throw new NotFoundException("Page not found.");
            }
        } catch (ValidationException e) {
            Flash.errors(req, e.getErrors());
        }
        redirectBack(req, resp, "/manage/maintenance");
    }
}
