package com.rms.model;

import com.rms.util.Formats;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class Reservation {

    private int id;
    private int resourceId;
    private String resourceName;
    private ResourceType resourceType;
    private String resourceLocation;
    private int resourceDepartmentId;
    private int userId;
    private String userFullName;
    private String userEmail;
    private Role userRole;
    private LocalDate reservationDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private ReservationPurpose purpose;
    private String notes;
    private ReservationStatus status;
    private String statusReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public LocalDateTime getStartDateTime() {
        return LocalDateTime.of(reservationDate, startTime);
    }

    public LocalDateTime getEndDateTime() {
        return LocalDateTime.of(reservationDate, endTime);
    }

    public String getDateLabel() {
        return Formats.date(reservationDate);
    }

    public String getTimeRange() {
        return Formats.time(startTime) + " – " + Formats.time(endTime);
    }

    public String getCreatedAtLabel() {
        return Formats.dateTime(createdAt);
    }

    public double getDurationHours() {
        return Duration.between(startTime, endTime).toMinutes() / 60.0;
    }

    /** The reservation has not started yet. */
    public boolean isUpcoming() {
        return getStartDateTime().isAfter(LocalDateTime.now());
    }

    /** Owners may cancel a pending/approved reservation before its start time. */
    public boolean isCancellable() {
        return status != null && status.isActive() && isUpcoming();
    }

    // ------------------------------------------------------------ accessors

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getResourceId() {
        return resourceId;
    }

    public void setResourceId(int resourceId) {
        this.resourceId = resourceId;
    }

    public String getResourceName() {
        return resourceName;
    }

    public void setResourceName(String resourceName) {
        this.resourceName = resourceName;
    }

    public ResourceType getResourceType() {
        return resourceType;
    }

    public void setResourceType(ResourceType resourceType) {
        this.resourceType = resourceType;
    }

    public String getResourceLocation() {
        return resourceLocation;
    }

    public void setResourceLocation(String resourceLocation) {
        this.resourceLocation = resourceLocation;
    }

    public int getResourceDepartmentId() {
        return resourceDepartmentId;
    }

    public void setResourceDepartmentId(int resourceDepartmentId) {
        this.resourceDepartmentId = resourceDepartmentId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getUserFullName() {
        return userFullName;
    }

    public void setUserFullName(String userFullName) {
        this.userFullName = userFullName;
    }

    public String getUserEmail() {
        return userEmail;
    }

    public void setUserEmail(String userEmail) {
        this.userEmail = userEmail;
    }

    public Role getUserRole() {
        return userRole;
    }

    public void setUserRole(Role userRole) {
        this.userRole = userRole;
    }

    public LocalDate getReservationDate() {
        return reservationDate;
    }

    public void setReservationDate(LocalDate reservationDate) {
        this.reservationDate = reservationDate;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public ReservationPurpose getPurpose() {
        return purpose;
    }

    public void setPurpose(ReservationPurpose purpose) {
        this.purpose = purpose;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public void setStatus(ReservationStatus status) {
        this.status = status;
    }

    public String getStatusReason() {
        return statusReason;
    }

    public void setStatusReason(String statusReason) {
        this.statusReason = statusReason;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
