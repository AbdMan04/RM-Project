package com.rms.controller;

import com.rms.exception.AccessDeniedException;
import com.rms.exception.NotFoundException;
import com.rms.exception.ValidationException;
import com.rms.model.Reservation;
import com.rms.model.ReservationPurpose;
import com.rms.model.ReservationStatus;
import com.rms.model.SessionUser;
import com.rms.service.ReservationService;
import com.rms.util.Formats;
import com.rms.util.Validator;
import com.rms.web.BaseServlet;
import com.rms.web.Flash;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Students and faculty members: request, view and cancel their own reservations. */
@WebServlet("/reservations/*")
public class ReservationServlet extends BaseServlet {

    private final ReservationService reservationService = new ReservationService();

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
        switch (action(req)) {
            case "create" -> create(req, resp);
            case "cancel" -> cancel(req, resp);
            default -> throw new NotFoundException("Page not found.");
        }
    }

    private void list(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser user = currentUser(req);
        List<Reservation> all = reservationService.listForUser(user.getId());
        ReservationStatus filter = ReservationStatus.parse(req.getParameter("status"));
        List<Reservation> upcoming = all.stream()
                .filter(r -> r.getStatus().isActive() && r.isUpcoming())
                .sorted((a, b) -> a.getStartDateTime().compareTo(b.getStartDateTime()))
                .toList();
        List<Reservation> history = all.stream()
                .filter(r -> !(r.getStatus().isActive() && r.isUpcoming()))
                .filter(r -> filter == null || r.getStatus() == filter)
                .toList();
        req.setAttribute("upcoming", upcoming);
        req.setAttribute("history", history);
        req.setAttribute("statusFilter", filter);
        req.setAttribute("statuses", ReservationStatus.values());
        render(req, resp, "reservations/list");
    }

    private void view(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser user = currentUser(req);
        Reservation reservation = reservationService.getForViewer(user, idParam(req, "id"));
        if (reservation.getUserId() != user.getId()) {
            throw new AccessDeniedException("You can only view your own reservations here.");
        }
        req.setAttribute("reservation", reservation);
        req.setAttribute("history", reservationService.history(reservation.getId()));
        render(req, resp, "reservations/detail");
    }

    private void create(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser user = currentUser(req);
        int resourceId = idParam(req, "resourceId");
        try {
            Reservation r = reservationService.create(user, resourceId,
                    Validator.parseDate(req.getParameter("date")),
                    Validator.parseTime(req.getParameter("start")),
                    Validator.parseTime(req.getParameter("end")),
                    Validator.parseEnum(ReservationPurpose.class, req.getParameter("purpose")),
                    req.getParameter("notes"));
            Flash.success(req, "Your request for \"" + r.getResourceName() + "\" on "
                    + Formats.date(r.getReservationDate()) + ", " + r.getTimeRange()
                    + " was submitted and is pending approval.");
            redirect(req, resp, "/reservations/view?id=" + r.getId());
        } catch (ValidationException e) {
            Flash.errors(req, e.getErrors());
            // back to the resource page with the user's input kept
            redirect(req, resp, "/resources/view?id=" + resourceId
                    + "&date=" + enc(req.getParameter("date"))
                    + "&start=" + enc(req.getParameter("start"))
                    + "&end=" + enc(req.getParameter("end"))
                    + "&purpose=" + enc(req.getParameter("purpose"))
                    + "#book");
        }
    }

    private void cancel(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser user = currentUser(req);
        try {
            reservationService.cancelByOwner(user, idParam(req, "id"), req.getParameter("reason"));
            Flash.success(req, "The reservation has been cancelled and the time slot is free again.");
        } catch (ValidationException e) {
            Flash.errors(req, e.getErrors());
        }
        redirectBack(req, resp, "/reservations");
    }

    private static String enc(String value) {
        return value == null ? "" : URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
