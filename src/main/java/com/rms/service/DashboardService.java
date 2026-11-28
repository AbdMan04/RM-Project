package com.rms.service;

import com.rms.dao.MaintenanceDao;
import com.rms.dao.ReservationDao;
import com.rms.dao.ReservationFilter;
import com.rms.dao.ResourceDao;
import com.rms.db.Db;
import com.rms.model.Reservation;
import com.rms.model.ReservationStatus;
import com.rms.model.SessionUser;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Collects the numbers shown on each role's dashboard. */
public class DashboardService {

    private final ReservationDao reservationDao = new ReservationDao();
    private final ResourceDao resourceDao = new ResourceDao();
    private final MaintenanceDao maintenanceDao = new MaintenanceDao();
    private final UserService userService = new UserService();

    /** Students and faculty members. */
    public Map<String, Object> forRequester(SessionUser user) {
        Map<String, Object> model = new HashMap<>();
        Db.withConnection(c -> {
            List<Reservation> all = reservationDao.findByUser(c, user.getId());
            List<Reservation> upcoming = reservationDao.findUpcomingByUser(c, user.getId(), LocalDateTime.now(), 5);
            model.put("upcoming", upcoming);
            model.put("pendingCount", all.stream().filter(r -> r.getStatus() == ReservationStatus.PENDING).count());
            model.put("approvedUpcomingCount", all.stream()
                    .filter(r -> r.getStatus() == ReservationStatus.APPROVED && r.isUpcoming()).count());
            model.put("totalCount", all.size());
            model.put("recentDecisions", all.stream()
                    .filter(r -> r.getStatus() == ReservationStatus.REJECTED || r.getStatus() == ReservationStatus.APPROVED)
                    .limit(3).toList());
            return null;
        });
        return model;
    }

    /** Laboratory and system administrators. */
    public Map<String, Object> forAdmin(SessionUser admin) {
        Integer scope = Permissions.departmentScope(admin);
        Map<String, Object> model = new HashMap<>();
        Db.withConnection(c -> {
            Map<ReservationStatus, Integer> counts = reservationDao.countByStatus(c, scope);
            model.put("statusCounts", counts);
            model.put("pendingCount", counts.get(ReservationStatus.PENDING));
            model.put("resourceCount", resourceDao.count(c, scope));
            model.put("activeMaintenanceCount", maintenanceDao.countActive(c, scope));
            model.put("todayApproved", reservationDao.findApprovedOn(c, LocalDate.now(), scope));
            List<Reservation> pending = reservationDao.findByFilter(c,
                    new ReservationFilter().setDepartmentId(scope).setStatus(ReservationStatus.PENDING));
            model.put("pendingPreview", pending.stream().limit(5).toList());
            return null;
        });
        if (admin.isSystemAdmin()) {
            Map<com.rms.model.Role, Integer> userCounts = userService.countByRole();
            model.put("userCounts", userCounts);
            model.put("userTotal", userCounts.values().stream().mapToInt(Integer::intValue).sum());
            model.put("blockedCount", userService.countBlocked());
        }
        return model;
    }
}
