package com.rms.model;

import java.util.LinkedHashMap;
import java.util.Map;

public class MeetingRoom extends Resource {

    private String roomNumber;
    private int seatingCapacity;
    private String facilities;

    @Override
    public ResourceType getType() {
        return ResourceType.MEETING_ROOM;
    }

    @Override
    public Map<String, String> getSpecificAttributes() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("Room number", roomNumber);
        map.put("Seating capacity", String.valueOf(seatingCapacity));
        map.put("Available facilities", facilities);
        return map;
    }

    @Override
    public String getAssetCode() {
        return "RM " + roomNumber;
    }

    @Override
    public Integer getEffectiveCapacity() {
        return getCapacity() != null ? getCapacity() : seatingCapacity;
    }

    public String getRoomNumber() {
        return roomNumber;
    }

    public void setRoomNumber(String roomNumber) {
        this.roomNumber = roomNumber;
    }

    public int getSeatingCapacity() {
        return seatingCapacity;
    }

    public void setSeatingCapacity(int seatingCapacity) {
        this.seatingCapacity = seatingCapacity;
    }

    public String getFacilities() {
        return facilities;
    }

    public void setFacilities(String facilities) {
        this.facilities = facilities;
    }
}
