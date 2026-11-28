package com.rms.service;

import com.rms.dao.ReservationDao;
import com.rms.dao.StatisticsDao;
import com.rms.db.Db;
import com.rms.model.ReservationStatus;
import com.rms.model.ResourceUsage;
import com.rms.model.SessionUser;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Reservation statistics and resource utilization (scoped to the administrator's department). */
public class StatisticsService {

    private final StatisticsDao statisticsDao = new StatisticsDao();
    private final ReservationDao reservationDao = new ReservationDao();

    public List<ResourceUsage> usage(SessionUser admin, LocalDate from, LocalDate to) {
        Permissions.requireAdmin(admin);
        return Db.withConnection(c -> statisticsDao.usage(c, Permissions.departmentScope(admin), from, to));
    }

    public Map<LocalDate, Integer> reservationsPerDay(SessionUser admin, LocalDate from, LocalDate to) {
        Permissions.requireAdmin(admin);
        return Db.withConnection(c -> statisticsDao.reservationsPerDay(c, Permissions.departmentScope(admin), from, to));
    }

    /** All-time reservation counts per status. */
    public Map<ReservationStatus, Integer> statusCounts(SessionUser admin) {
        Permissions.requireAdmin(admin);
        return Db.withConnection(c -> reservationDao.countByStatus(c, Permissions.departmentScope(admin)));
    }
}
