package com.rms.factory;

import com.rms.model.MeetingRoom;
import com.rms.model.ResourceType;

/** Concrete creator for {@link MeetingRoom}. */
public class MeetingRoomFactory extends ResourceFactory<MeetingRoom> {

    @Override
    protected MeetingRoom createResource() {
        return new MeetingRoom();
    }

    @Override
    public ResourceType getResourceType() {
        return ResourceType.MEETING_ROOM;
    }

    @Override
    protected void populateSpecificFields(MeetingRoom room, FieldReader reader) {
        room.setRoomNumber(reader.text("room_number", "Room number", true, 30));
        Integer seats = reader.integer("seating_capacity", "Seating capacity", true, 1, 10_000);
        room.setSeatingCapacity(seats == null ? 0 : seats);
        room.setFacilities(reader.text("facilities", "Available facilities", false, 2000));
    }
}
