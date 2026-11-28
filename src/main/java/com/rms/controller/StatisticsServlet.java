package com.rms.controller;

import com.rms.model.ReservationStatus;
import com.rms.model.ResourceUsage;
import com.rms.model.SessionUser;
import com.rms.service.StatisticsService;
import com.rms.util.Formats;
import com.rms.util.Json;
import com.rms.util.Validator;
import com.rms.web.BaseServlet;
import com.rms.web.Flash;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

/** Reservation statistics and resource utilization for administrators. */
@WebServlet("/manage/statistics")
public class StatisticsServlet extends BaseServlet {

    private static final int MAX_RANGE_DAYS = 366;

    private final StatisticsService statisticsService = new StatisticsService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser admin = currentUser(req);
        LocalDate today = LocalDate.now();
        LocalDate from = Validator.parseDate(req.getParameter("from"));
        LocalDate to = Validator.parseDate(req.getParameter("to"));
        if (from == null) {
            from = today.minusDays(30);
        }
        if (to == null) {
            to = today.plusDays(30);
        }
        if (to.isBefore(from) || ChronoUnit.DAYS.between(from, to) > MAX_RANGE_DAYS) {
            Flash.warning(req, "Choose a period of at most one year where the end date is after the start date.");
            from = today.minusDays(30);
            to = today.plusDays(30);
        }

        List<ResourceUsage> usage = statisticsService.usage(admin, from, to);
        Map<LocalDate, Integer> perDay = statisticsService.reservationsPerDay(admin, from, to);
        Map<ReservationStatus, Integer> statusCounts = statisticsService.statusCounts(admin);

        int totalRequests = usage.stream().mapToInt(ResourceUsage::getTotalRequests).sum();
        double bookedHours = usage.stream().mapToDouble(ResourceUsage::getBookedHours).sum();
        double availableHours = usage.stream().mapToDouble(ResourceUsage::getAvailableHours).sum();
        int decided = usage.stream().mapToInt(u -> u.getApproved() + u.getCompleted() + u.getRejected()).sum();
        int accepted = usage.stream().mapToInt(u -> u.getApproved() + u.getCompleted()).sum();

        req.setAttribute("from", from);
        req.setAttribute("to", to);
        req.setAttribute("periodLabel", Formats.shortDate(from) + " – " + Formats.shortDate(to));
        req.setAttribute("usage", usage);
        req.setAttribute("statusCounts", statusCounts);
        req.setAttribute("statusTotal", statusCounts.values().stream().mapToInt(Integer::intValue).sum());
        req.setAttribute("perDay", perDay);
        req.setAttribute("statuses", ReservationStatus.values());
        req.setAttribute("totalRequests", totalRequests);
        req.setAttribute("bookedHours", bookedHours);
        req.setAttribute("overallUtilization", availableHours <= 0 ? 0 : Math.round(bookedHours / availableHours * 1000) / 10.0);
        req.setAttribute("approvalRate", decided == 0 ? null : Math.round(accepted * 1000.0 / decided) / 10.0);

        // chart data (JSON, escaped for safe embedding)
        List<ResourceUsage> top = usage.stream().filter(u -> u.getAvailableHours() > 0).limit(10).toList();
        req.setAttribute("chartUsageLabels", Json.strings(top.stream().map(ResourceUsage::getResourceName).toList()));
        req.setAttribute("chartUsageValues", Json.numbers(top.stream().map(ResourceUsage::getUtilizationPercent).toList()));
        req.setAttribute("chartDayLabels", Json.strings(perDay.keySet().stream().map(d -> Formats.SHORT_DATE.format(d)).toList()));
        req.setAttribute("chartDayValues", Json.numbers(perDay.values()));
        render(req, resp, "manage/statistics");
    }
}
