package com.rms.web;

import com.rms.model.ComputerWorkstation;
import com.rms.model.Laboratory;
import com.rms.model.MeetingRoom;
import com.rms.model.Resource;
import com.rms.model.ScientificEquipment;
import com.rms.util.Formats;

import java.util.HashMap;
import java.util.Map;

/** Turns a resource into the field map used to pre-fill the edit form (same names as the factories read). */
public final class ResourceFormMapper {

    private ResourceFormMapper() {
    }

    public static Map<String, String> toForm(Resource r) {
        Map<String, String> f = new HashMap<>();
        f.put("name", r.getName());
        f.put("description", r.getDescription());
        f.put("category_id", r.getCategoryId() == null ? "" : String.valueOf(r.getCategoryId()));
        f.put("department_id", String.valueOf(r.getDepartmentId()));
        f.put("faculty_id", String.valueOf(r.getFacultyId()));
        f.put("location", r.getLocation());
        f.put("capacity", r.getCapacity() == null ? "" : String.valueOf(r.getCapacity()));
        f.put("status", r.getStatus().name());
        f.put("open_time", Formats.time(r.getOpenTime()));
        f.put("close_time", Formats.time(r.getCloseTime()));
        f.put("access_level", r.getAccessLevel().name());
        f.put("own_department_only", r.isOwnDepartmentOnly() ? "on" : "");
        if (r instanceof Laboratory lab) {
            f.put("lab_number", lab.getLabNumber());
            f.put("supervisor", lab.getSupervisor());
            f.put("available_workstations", String.valueOf(lab.getAvailableWorkstations()));
            f.put("supported_activities", lab.getSupportedActivities());
        } else if (r instanceof ComputerWorkstation cw) {
            f.put("specifications", cw.getSpecifications());
            f.put("installed_software", cw.getInstalledSoftware());
            f.put("operating_system", cw.getOperatingSystem());
        } else if (r instanceof ScientificEquipment se) {
            f.put("equipment_model", se.getEquipmentModel());
            f.put("serial_number", se.getSerialNumber());
            f.put("usage_instructions", se.getUsageInstructions());
            f.put("required_training", se.getRequiredTraining());
            f.put("authorization_required", se.isAuthorizationRequired() ? "on" : "");
        } else if (r instanceof MeetingRoom mr) {
            f.put("room_number", mr.getRoomNumber());
            f.put("seating_capacity", String.valueOf(mr.getSeatingCapacity()));
            f.put("facilities", mr.getFacilities());
        }
        return f;
    }
}
