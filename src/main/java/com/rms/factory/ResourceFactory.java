package com.rms.factory;

import com.rms.exception.ValidationException;
import com.rms.model.AccessLevel;
import com.rms.model.Resource;
import com.rms.model.ResourceStatus;
import com.rms.model.ResourceType;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * <h2>Factory Method pattern - Creator</h2>
 *
 * <p>Every {@link Resource} in the system is created through a
 * {@code ResourceFactory}. The abstract creator defines the creation algorithm
 * once ({@link #create(FieldSource, List)}): instantiate the product, fill the
 * fields every resource shares, then fill the type-specific fields.</p>
 *
 * <p>The step that varies - <em>which</em> class to instantiate - is the
 * factory method {@link #createResource()}, implemented by one concrete
 * creator per resource type:</p>
 * <ul>
 *   <li>{@link LaboratoryFactory} creates a {@link com.rms.model.Laboratory}</li>
 *   <li>{@link ComputerWorkstationFactory} creates a {@link com.rms.model.ComputerWorkstation}</li>
 *   <li>{@link ScientificEquipmentFactory} creates a {@link com.rms.model.ScientificEquipment}</li>
 *   <li>{@link MeetingRoomFactory} creates a {@link com.rms.model.MeetingRoom}</li>
 * </ul>
 *
 * <p>Client code (servlets, DAOs) only depends on this abstract class and gets
 * the right concrete factory from {@link ResourceFactoryProvider}, so adding a
 * fifth resource type means adding one product class and one factory class -
 * no {@code switch} statements to update.</p>
 *
 * @param <T> the concrete resource class produced
 */
public abstract class ResourceFactory<T extends Resource> {

    /** The factory method: subclasses decide which concrete resource to instantiate. */
    protected abstract T createResource();

    /** The resource type this factory produces. */
    public abstract ResourceType getResourceType();

    /** Reads and validates the fields that only this resource type has. */
    protected abstract void populateSpecificFields(T resource, FieldReader reader);

    /**
     * Creates a fully populated resource. Validation problems are appended to
     * {@code errors}; the caller decides whether to reject the result.
     */
    public final T create(FieldSource source, List<String> errors) {
        T resource = createResource();
        FieldReader reader = new FieldReader(source, errors);
        populateCommonFields(resource, reader);
        populateSpecificFields(resource, reader);
        return resource;
    }

    /** Creates a resource and throws {@link ValidationException} if any field is invalid. */
    public final T create(FieldSource source) {
        List<String> errors = new ArrayList<>();
        T resource = create(source, errors);
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        return resource;
    }

    /** Fields shared by every resource type (same for all factories). */
    private void populateCommonFields(Resource resource, FieldReader reader) {
        resource.setName(reader.text("name", "Resource name", true, 120));
        resource.setDescription(reader.text("description", "Description", false, 2000));
        resource.setCategoryId(reader.integer("category_id", "Category", false, 1, Integer.MAX_VALUE));
        Integer departmentId = reader.integer("department_id", "Faculty / Department", true, 1, Integer.MAX_VALUE);
        if (departmentId != null) {
            resource.setDepartmentId(departmentId);
        }
        resource.setLocation(reader.text("location", "Location", true, 160));
        resource.setCapacity(reader.integer("capacity", "Capacity", false, 1, 10_000));
        resource.setStatus(reader.enumValue("status", ResourceStatus.class, "Availability status", ResourceStatus.AVAILABLE));

        LocalTime open = reader.time("open_time", "Opening time", true);
        LocalTime close = reader.time("close_time", "Closing time", true);
        if (open != null && close != null && !close.isAfter(open)) {
            reader.addError("Closing time must be after opening time.");
        }
        resource.setOpenTime(open);
        resource.setCloseTime(close);

        resource.setAccessLevel(reader.enumValue("access_level", AccessLevel.class, "Access level", AccessLevel.ALL_USERS));
        resource.setOwnDepartmentOnly(reader.bool("own_department_only"));
    }
}
