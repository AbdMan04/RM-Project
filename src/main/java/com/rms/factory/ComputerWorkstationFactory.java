package com.rms.factory;

import com.rms.model.ComputerWorkstation;
import com.rms.model.ResourceType;

/** Concrete creator for {@link ComputerWorkstation}. */
public class ComputerWorkstationFactory extends ResourceFactory<ComputerWorkstation> {

    @Override
    protected ComputerWorkstation createResource() {
        return new ComputerWorkstation();
    }

    @Override
    public ResourceType getResourceType() {
        return ResourceType.COMPUTER_WORKSTATION;
    }

    @Override
    protected void populateSpecificFields(ComputerWorkstation workstation, FieldReader reader) {
        workstation.setSpecifications(reader.text("specifications", "Computer specifications", true, 2000));
        workstation.setInstalledSoftware(reader.text("installed_software", "Installed software", false, 2000));
        workstation.setOperatingSystem(reader.text("operating_system", "Operating system", true, 80));
    }
}
