package com.rms.controller;

import com.rms.dao.ReservationFilter;
import com.rms.exception.NotFoundException;
import com.rms.exception.ValidationException;
import com.rms.model.Reservation;
import com.rms.model.ReservationStatus;
import com.rms.model.SessionUser;
import com.rms.search.SearchCriteria;
import com.rms.service.ImageStorageService;
import com.rms.service.ReservationService;
import com.rms.service.ResourceService;
import com.rms.util.Validator;
import com.rms.web.AppContextListener;
import com.rms.web.BaseServlet;
import com.rms.web.Flash;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Administrators: review requests (approve / reject with reason), cancel,
 * mark completed. Lab admins see their department's resources; system admins
 * see all reservations.
 */
@WebServlet("/manage/reservations/*")
public class ManageReservationServlet extends BaseServlet {

    private final ReservationService reservationService = new ReservationService();
    private ResourceService resourceService;

    @Override
    public void init() {
        resourceService = new ResourceService(
                (ImageStorageService) getServletContext().getAttribute(AppContextListener.IMAGE_STORAGE));
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        switch (action(req)) {
            case "" -> list(req, resp);
            case "view" -> view(req, resp);
            default -> throw new NotFoundException("Page not found.");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser admin = currentUser(req);
        int id = idParam(req, "id");
        String reason = req.getParameter("reason");
        try {
            switch (action(req)) {
                case "approve" -> {
                    reservationService.approve(admin, id);
                    Flash.success(req, "Reservation #" + id + " has been approved.");
                }
                case "reject" -> {
                    reservationService.reject(admin, id, reason);
                    Flash.success(req, "Reservation #" + id + " has been rejected.");
                }
                case "cancel" -> {
                    reservationService.cancelByAdmin(admin, id, reason);
                    Flash.success(req, "Reservation #" + id + " has been cancelled.");
                }
                case "complete" -> {
                    reservationService.complete(admin, id);
                    Flash.success(req, "Reservation #" + id + " has been marked as completed.");
                }
                default -> throw new NotFoundException("Page not found.");
            }
        } catch (ValidationException e) {
            Flash.errors(req, e.getErrors());
        }
        redirectBack(req, resp, "/manage/reservations");
    }

    private void list(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser admin = currentUser(req);
        // default view: the approval queue
        String statusParam = req.getParameter("status");
        ReservationStatus status = statusParam == null ? ReservationStatus.PENDING : ReservationStatus.parse(statusParam);
        ReservationFilter filter = new ReservationFilter()
                .setStatus(status)
                .setResourceId(intParam(req, "resourceId"))
                .setFromDate(Validator.parseDate(req.getParameter("from")))
                .setToDate(Validator.parseDate(req.getParameter("to")))
                .setUserText(param(req, "q"));
        req.setAttribute("reservations", reservationService.listForAdmin(admin, filter));
        req.setAttribute("selectedStatus", status == null ? "ALL" : status.name());
        req.setAttribute("statuses", ReservationStatus.values());
        req.setAttribute("resources", resourceService.listForAdmin(admin, new SearchCriteria()));
        req.setAttribute("currentUrl", req.getServletPath() + (req.getPathInfo() == null ? "" : req.getPathInfo())
                + (req.getQueryString() == null ? "" : "?" + req.getQueryString()));
        render(req, resp, "manage/reservations");
    }

    private void view(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser admin = currentUser(req);
        Reservation reservation = reservationService.getForViewer(admin, idParam(req, "id"));
        req.setAttribute("reservation", reservation);
        req.setAttribute("history", reservationService.history(reservation.getId()));
        render(req, resp, "manage/reservation-detail");
    }
}
