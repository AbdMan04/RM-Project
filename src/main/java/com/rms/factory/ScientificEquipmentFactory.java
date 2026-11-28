package com.rms.factory;

import com.rms.model.ResourceType;
import com.rms.model.ScientificEquipment;

/** Concrete creator for {@link ScientificEquipment}. */
public class ScientificEquipmentFactory extends ResourceFactory<ScientificEquipment> {

    @Override
    protected ScientificEquipment createResource() {
        return new ScientificEquipment();
    }

    @Override
    public ResourceType getResourceType() {
        return ResourceType.SCIENTIFIC_EQUIPMENT;
    }

    @Override
    protected void populateSpecificFields(ScientificEquipment equipment, FieldReader reader) {
        equipment.setEquipmentModel(reader.text("equipment_model", "Equipment model", true, 120));
        equipment.setSerialNumber(reader.text("serial_number", "Equipment serial number", true, 80));
        equipment.setUsageInstructions(reader.text("usage_instructions", "Usage instructions", false, 4000));
        equipment.setRequiredTraining(reader.text("required_training", "Required training / authorization", false, 2000));
        equipment.setAuthorizationRequired(reader.bool("authorization_required"));
        if (equipment.isAuthorizationRequired() && equipment.getRequiredTraining() == null) {
            reader.addError("Describe the required training when authorization is required.");
        }
    }
}
