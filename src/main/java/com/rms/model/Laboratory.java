package com.rms.model;

import java.util.LinkedHashMap;
import java.util.Map;

public class Laboratory extends Resource {

    private String labNumber;
    private String supervisor;
    private int availableWorkstations;
    private String supportedActivities;

    @Override
    public ResourceType getType() {
        return ResourceType.LABORATORY;
    }

    @Override
    public Map<String, String> getSpecificAttributes() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("Laboratory number", labNumber);
        map.put("Laboratory supervisor", supervisor);
        map.put("Available workstations", String.valueOf(availableWorkstations));
        map.put("Supported activities", supportedActivities);
        return map;
    }

    @Override
    public String getAssetCode() {
        return "LAB " + labNumber;
    }

    public String getLabNumber() {
        return labNumber;
    }

    public void setLabNumber(String labNumber) {
        this.labNumber = labNumber;
    }

    public String getSupervisor() {
        return supervisor;
    }

    public void setSupervisor(String supervisor) {
        this.supervisor = supervisor;
    }

    public int getAvailableWorkstations() {
        return availableWorkstations;
    }

    public void setAvailableWorkstations(int availableWorkstations) {
        this.availableWorkstations = availableWorkstations;
    }

    public String getSupportedActivities() {
        return supportedActivities;
    }

    public void setSupportedActivities(String supportedActivities) {
        this.supportedActivities = supportedActivities;
    }
}
