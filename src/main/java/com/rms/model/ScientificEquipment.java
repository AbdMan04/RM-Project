package com.rms.model;

import java.util.LinkedHashMap;
import java.util.Map;

public class ScientificEquipment extends Resource {

    private String equipmentModel;
    private String serialNumber;
    private String usageInstructions;
    private String requiredTraining;
    private boolean authorizationRequired;

    @Override
    public ResourceType getType() {
        return ResourceType.SCIENTIFIC_EQUIPMENT;
    }

    @Override
    public Map<String, String> getSpecificAttributes() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("Equipment model", equipmentModel);
        map.put("Serial number", serialNumber);
        map.put("Usage instructions", usageInstructions);
        map.put("Required training / authorization", requiredTraining);
        map.put("Students need authorization", authorizationRequired ? "Yes - only authorized students can see and book it" : "No");
        return map;
    }

    @Override
    public String getAssetCode() {
        return "EQ " + serialNumber;
    }

    @Override
    public boolean isAuthorizationRequired() {
        return authorizationRequired;
    }

    public String getEquipmentModel() {
        return equipmentModel;
    }

    public void setEquipmentModel(String equipmentModel) {
        this.equipmentModel = equipmentModel;
    }

    public String getSerialNumber() {
        return serialNumber;
    }

    public void setSerialNumber(String serialNumber) {
        this.serialNumber = serialNumber;
    }

    public String getUsageInstructions() {
        return usageInstructions;
    }

    public void setUsageInstructions(String usageInstructions) {
        this.usageInstructions = usageInstructions;
    }

    public String getRequiredTraining() {
        return requiredTraining;
    }

    public void setRequiredTraining(String requiredTraining) {
        this.requiredTraining = requiredTraining;
    }

    public void setAuthorizationRequired(boolean authorizationRequired) {
        this.authorizationRequired = authorizationRequired;
    }
}
