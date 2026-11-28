package com.rms.factory;

import com.rms.exception.ValidationException;
import com.rms.model.AccessLevel;
import com.rms.model.ComputerWorkstation;
import com.rms.model.Laboratory;
import com.rms.model.MeetingRoom;
import com.rms.model.Resource;
import com.rms.model.ResourceStatus;
import com.rms.model.ResourceType;
import com.rms.model.ScientificEquipment;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Demonstrates resource creation through the Factory Method pattern. */
@DisplayName("Factory Method: ResourceFactory")
class ResourceFactoryTest {

    private static Map<String, String> commonFields() {
        Map<String, String> f = new HashMap<>();
        f.put("name", "Test Resource");
        f.put("description", "Used in tests");
        f.put("department_id", "6");
        f.put("location", "IT Building, Room 201");
        f.put("capacity", "25");
        f.put("open_time", "08:00");
        f.put("close_time", "18:00");
        f.put("access_level", "FACULTY_ONLY");
        f.put("own_department_only", "on");
        return f;
    }

    private static Resource create(ResourceType type, Map<String, String> fields) {
        return ResourceFactoryProvider.getFactory(type).create(new MapFieldSource(fields));
    }

    @Test
    @DisplayName("there is a concrete factory for every resource type")
    void providerHasAFactoryForEveryType() {
        for (ResourceType type : ResourceType.values()) {
            ResourceFactory<?> factory = ResourceFactoryProvider.getFactory(type);
            assertEquals(type, factory.getResourceType());
        }
        assertEquals(ResourceType.values().length, ResourceFactoryProvider.all().size());
    }

    @Test
    @DisplayName("LaboratoryFactory creates a Laboratory with common and specific fields")
    void laboratoryFactoryCreatesLaboratory() {
        Map<String, String> f = commonFields();
        f.put("lab_number", "IT-201");
        f.put("supervisor", "Eng. Lina");
        f.put("available_workstations", "30");
        f.put("supported_activities", "Programming");

        Resource r = create(ResourceType.LABORATORY, f);

        Laboratory lab = assertInstanceOf(Laboratory.class, r);
        assertEquals(ResourceType.LABORATORY, lab.getType());
        assertEquals("IT-201", lab.getLabNumber());
        assertEquals("Eng. Lina", lab.getSupervisor());
        assertEquals(30, lab.getAvailableWorkstations());
        assertEquals("Test Resource", lab.getName());
        assertEquals(6, lab.getDepartmentId());
        assertEquals(25, lab.getCapacity());
        assertEquals(LocalTime.of(8, 0), lab.getOpenTime());
        assertEquals(AccessLevel.FACULTY_ONLY, lab.getAccessLevel());
        assertTrue(lab.isOwnDepartmentOnly());
        assertEquals(ResourceStatus.AVAILABLE, lab.getStatus(), "status defaults to Available");
        assertEquals("LAB IT-201", lab.getAssetCode());
    }

    @Test
    @DisplayName("ComputerWorkstationFactory creates a ComputerWorkstation")
    void workstationFactoryCreatesWorkstation() {
        Map<String, String> f = commonFields();
        f.put("specifications", "RTX 4090, 64 GB RAM");
        f.put("installed_software", "MATLAB");
        f.put("operating_system", "Ubuntu 24.04");

        ComputerWorkstation ws = assertInstanceOf(ComputerWorkstation.class, create(ResourceType.COMPUTER_WORKSTATION, f));
        assertEquals("RTX 4090, 64 GB RAM", ws.getSpecifications());
        assertEquals("MATLAB", ws.getInstalledSoftware());
        assertEquals("Ubuntu 24.04", ws.getOperatingSystem());
    }

    @Test
    @DisplayName("ScientificEquipmentFactory creates ScientificEquipment")
    void equipmentFactoryCreatesEquipment() {
        Map<String, String> f = commonFields();
        f.put("equipment_model", "GC-2030");
        f.put("serial_number", "SN-1");
        f.put("usage_instructions", "Warm up first");
        f.put("required_training", "CHEM-201");
        f.put("authorization_required", "on");

        ScientificEquipment eq = assertInstanceOf(ScientificEquipment.class, create(ResourceType.SCIENTIFIC_EQUIPMENT, f));
        assertEquals("GC-2030", eq.getEquipmentModel());
        assertEquals("SN-1", eq.getSerialNumber());
        assertTrue(eq.isAuthorizationRequired());
    }

    @Test
    @DisplayName("MeetingRoomFactory creates a MeetingRoom")
    void meetingRoomFactoryCreatesMeetingRoom() {
        Map<String, String> f = commonFields();
        f.remove("capacity");
        f.put("room_number", "M-105");
        f.put("seating_capacity", "12");
        f.put("facilities", "Projector");

        MeetingRoom room = assertInstanceOf(MeetingRoom.class, create(ResourceType.MEETING_ROOM, f));
        assertEquals("M-105", room.getRoomNumber());
        assertEquals(12, room.getSeatingCapacity());
        assertNull(room.getCapacity());
        assertEquals(12, room.getEffectiveCapacity(), "falls back to the seating capacity");
    }

    @Test
    @DisplayName("every missing required field is reported at once")
    void missingFieldsAreReported() {
        List<String> errors = new ArrayList<>();
        ResourceFactoryProvider.getFactory(ResourceType.LABORATORY).create(new MapFieldSource(Map.of()), errors);

        assertTrue(errors.contains("Resource name is required."));
        assertTrue(errors.contains("Location is required."));
        assertTrue(errors.contains("Opening time is required."));
        assertTrue(errors.contains("Laboratory number is required."));
        assertTrue(errors.contains("Laboratory supervisor is required."));
    }

    @Test
    @DisplayName("invalid values are rejected with a ValidationException")
    void invalidValuesThrow() {
        Map<String, String> f = commonFields();
        f.put("close_time", "07:00");          // before opening time
        f.put("capacity", "-3");
        f.put("room_number", "R1");
        f.put("seating_capacity", "lots");

        ValidationException ex = assertThrows(ValidationException.class, () -> create(ResourceType.MEETING_ROOM, f));
        assertTrue(ex.getErrors().contains("Closing time must be after opening time."));
        assertTrue(ex.getErrors().contains("Capacity must be between 1 and 10000."));
        assertTrue(ex.getErrors().contains("Seating capacity must be a whole number."));
    }

    @Test
    @DisplayName("the same factory also rebuilds resources from database-style values")
    void factoryReadsDatabaseFormats() {
        Map<String, String> f = commonFields();
        f.put("open_time", "07:30:00");        // TIME column
        f.put("own_department_only", "0");     // BOOLEAN column
        f.put("equipment_model", "UV-1900");
        f.put("serial_number", "UV-1");
        f.put("required_training", "Spectroscopy induction");
        f.put("authorization_required", "1");

        ScientificEquipment eq = assertInstanceOf(ScientificEquipment.class, create(ResourceType.SCIENTIFIC_EQUIPMENT, f));
        assertEquals(LocalTime.of(7, 30), eq.getOpenTime());
        assertFalse(eq.isOwnDepartmentOnly());
        assertTrue(eq.isAuthorizationRequired());
    }

    @Test
    @DisplayName("each call creates a new object")
    void eachCallCreatesANewInstance() {
        Map<String, String> f = commonFields();
        f.put("room_number", "R1");
        f.put("seating_capacity", "5");
        Resource a = create(ResourceType.MEETING_ROOM, f);
        Resource b = create(ResourceType.MEETING_ROOM, f);
        assertFalse(a == b);
        assertSame(ResourceFactoryProvider.getFactory(ResourceType.MEETING_ROOM),
                ResourceFactoryProvider.getFactory(ResourceType.MEETING_ROOM), "factories are reused");
    }
}
