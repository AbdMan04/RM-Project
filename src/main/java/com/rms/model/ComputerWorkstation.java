package com.rms.model;

import java.util.LinkedHashMap;
import java.util.Map;

public class ComputerWorkstation extends Resource {

    private String specifications;
    private String installedSoftware;
    private String operatingSystem;

    @Override
    public ResourceType getType() {
        return ResourceType.COMPUTER_WORKSTATION;
    }

    @Override
    public Map<String, String> getSpecificAttributes() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("Computer specifications", specifications);
        map.put("Installed software", installedSoftware);
        map.put("Operating system", operatingSystem);
        return map;
    }

    @Override
    public String getAssetCode() {
        return String.format("WS %04d", getId());
    }

    public String getSpecifications() {
        return specifications;
    }

    public void setSpecifications(String specifications) {
        this.specifications = specifications;
    }

    public String getInstalledSoftware() {
        return installedSoftware;
    }

    public void setInstalledSoftware(String installedSoftware) {
        this.installedSoftware = installedSoftware;
    }

    public String getOperatingSystem() {
        return operatingSystem;
    }

    public void setOperatingSystem(String operatingSystem) {
        this.operatingSystem = operatingSystem;
    }
}
