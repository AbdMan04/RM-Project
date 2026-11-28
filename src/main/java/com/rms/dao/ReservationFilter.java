package com.rms.dao;

import com.rms.model.ReservationStatus;

import java.time.LocalDate;

/** Optional filters for the administrator reservation list. Null fields are ignored. */
public class ReservationFilter {

    private Integer departmentId;
    private Integer resourceId;
    private ReservationStatus status;
    private LocalDate fromDate;
    private LocalDate toDate;
    private String userText;

    public Integer getDepartmentId() {
        return departmentId;
    }

    public ReservationFilter setDepartmentId(Integer departmentId) {
        this.departmentId = departmentId;
        return this;
    }

    public Integer getResourceId() {
        return resourceId;
    }

    public ReservationFilter setResourceId(Integer resourceId) {
        this.resourceId = resourceId;
        return this;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public ReservationFilter setStatus(ReservationStatus status) {
        this.status = status;
        return this;
    }

    public LocalDate getFromDate() {
        return fromDate;
    }

    public ReservationFilter setFromDate(LocalDate fromDate) {
        this.fromDate = fromDate;
        return this;
    }

    public LocalDate getToDate() {
        return toDate;
    }

    public ReservationFilter setToDate(LocalDate toDate) {
        this.toDate = toDate;
        return this;
    }

    public String getUserText() {
        return userText;
    }

    public ReservationFilter setUserText(String userText) {
        this.userText = userText;
        return this;
    }
}
