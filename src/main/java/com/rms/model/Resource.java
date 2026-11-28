package com.rms.model;

import com.rms.util.Formats;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Map;

/**
 * Common part of every reservable resource. Concrete types are created only
 * through {@link com.rms.factory.ResourceFactory} (Factory Method pattern).
 */
public abstract class Resource {

    private int id;
    private String name;
    private String description;
    private Integer categoryId;
    private String categoryName;
    private int departmentId;
    private String departmentName;
    private int facultyId;
    private String facultyName;
    private String location;
    private Integer capacity;
    private ResourceStatus status = ResourceStatus.AVAILABLE;
    private LocalTime openTime;
    private LocalTime closeTime;
    private String imagePath;
    private AccessLevel accessLevel = AccessLevel.ALL_USERS;
    private boolean ownDepartmentOnly;
    private Integer createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** The concrete type of this resource. */
    public abstract ResourceType getType();

    /** Type-specific fields as label/value pairs, in display order. */
    public abstract Map<String, String> getSpecificAttributes();

    /** Short inventory-style code shown on cards, e.g. "LAB IT-201" or "EQ GC2030-0047". */
    public abstract String getAssetCode();

    /** Whether a user needs a training authorization before using it. */
    public boolean isAuthorizationRequired() {
        return false;
    }

    /** Capacity used for searching / display (subclasses may fall back to their own field). */
    public Integer getEffectiveCapacity() {
        return capacity;
    }

    public boolean isBookable() {
        return status != null && status.isBookable();
    }

    public boolean isWithinOperatingHours(LocalTime start, LocalTime end) {
        return openTime != null && closeTime != null
                && !start.isBefore(openTime) && !end.isAfter(closeTime);
    }

    public String getOperatingHours() {
        return Formats.time(openTime) + " – " + Formats.time(closeTime);
    }

    public boolean isHasImage() {
        return imagePath != null && !imagePath.isBlank();
    }

    // ------------------------------------------------------------ accessors

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Integer categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public int getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(int departmentId) {
        this.departmentId = departmentId;
    }

    public String getDepartmentName() {
        return departmentName;
    }

    public void setDepartmentName(String departmentName) {
        this.departmentName = departmentName;
    }

    public int getFacultyId() {
        return facultyId;
    }

    public void setFacultyId(int facultyId) {
        this.facultyId = facultyId;
    }

    public String getFacultyName() {
        return facultyName;
    }

    public void setFacultyName(String facultyName) {
        this.facultyName = facultyName;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public Integer getCapacity() {
        return capacity;
    }

    public void setCapacity(Integer capacity) {
        this.capacity = capacity;
    }

    public ResourceStatus getStatus() {
        return status;
    }

    public void setStatus(ResourceStatus status) {
        this.status = status;
    }

    public LocalTime getOpenTime() {
        return openTime;
    }

    public void setOpenTime(LocalTime openTime) {
        this.openTime = openTime;
    }

    public LocalTime getCloseTime() {
        return closeTime;
    }

    public void setCloseTime(LocalTime closeTime) {
        this.closeTime = closeTime;
    }

    public String getOpenTimeLabel() {
        return Formats.time(openTime);
    }

    public String getCloseTimeLabel() {
        return Formats.time(closeTime);
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public AccessLevel getAccessLevel() {
        return accessLevel;
    }

    public void setAccessLevel(AccessLevel accessLevel) {
        this.accessLevel = accessLevel;
    }

    public boolean isOwnDepartmentOnly() {
        return ownDepartmentOnly;
    }

    public void setOwnDepartmentOnly(boolean ownDepartmentOnly) {
        this.ownDepartmentOnly = ownDepartmentOnly;
    }

    public Integer getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(Integer createdBy) {
        this.createdBy = createdBy;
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
