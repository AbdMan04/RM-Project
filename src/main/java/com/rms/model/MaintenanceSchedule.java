package com.rms.model;

import com.rms.util.Formats;

import java.time.LocalDateTime;

public class MaintenanceSchedule {

    private int id;
    private int resourceId;
    private String resourceName;
    private int resourceDepartmentId;
    private LocalDateTime startDateTime;
    private LocalDateTime endDateTime;
    private String description;
    private MaintenanceStatus status;
    private Integer scheduledBy;
    private String scheduledByName;
    private LocalDateTime createdAt;

    public String getPeriodLabel() {
        if (startDateTime.toLocalDate().equals(endDateTime.toLocalDate())) {
            return Formats.date(startDateTime.toLocalDate()) + ", "
                    + Formats.time(startDateTime.toLocalTime()) + " – " + Formats.time(endDateTime.toLocalTime());
        }
        return Formats.dateTime(startDateTime) + " – " + Formats.dateTime(endDateTime);
    }

    public boolean isActive() {
        return status != null && status.isActive();
    }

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

    public int getResourceDepartmentId() {
        return resourceDepartmentId;
    }

    public void setResourceDepartmentId(int resourceDepartmentId) {
        this.resourceDepartmentId = resourceDepartmentId;
    }

    public LocalDateTime getStartDateTime() {
        return startDateTime;
    }

    public void setStartDateTime(LocalDateTime startDateTime) {
        this.startDateTime = startDateTime;
    }

    public LocalDateTime getEndDateTime() {
        return endDateTime;
    }

    public void setEndDateTime(LocalDateTime endDateTime) {
        this.endDateTime = endDateTime;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public MaintenanceStatus getStatus() {
        return status;
    }

    public void setStatus(MaintenanceStatus status) {
        this.status = status;
    }

    public Integer getScheduledBy() {
        return scheduledBy;
    }

    public void setScheduledBy(Integer scheduledBy) {
        this.scheduledBy = scheduledBy;
    }

    public String getScheduledByName() {
        return scheduledByName;
    }

    public void setScheduledByName(String scheduledByName) {
        this.scheduledByName = scheduledByName;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
