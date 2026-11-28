package com.rms.factory;

import com.rms.model.Laboratory;
import com.rms.model.ResourceType;

/** Concrete creator for {@link Laboratory}. */
public class LaboratoryFactory extends ResourceFactory<Laboratory> {

    @Override
    protected Laboratory createResource() {
        return new Laboratory();
    }

    @Override
    public ResourceType getResourceType() {
        return ResourceType.LABORATORY;
    }

    @Override
    protected void populateSpecificFields(Laboratory lab, FieldReader reader) {
        lab.setLabNumber(reader.text("lab_number", "Laboratory number", true, 30));
        lab.setSupervisor(reader.text("supervisor", "Laboratory supervisor", true, 120));
        Integer workstations = reader.integer("available_workstations", "Available workstations", true, 0, 1000);
        lab.setAvailableWorkstations(workstations == null ? 0 : workstations);
        lab.setSupportedActivities(reader.text("supported_activities", "Supported activities", false, 2000));
    }
}
