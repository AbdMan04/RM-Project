package com.rms.service;

import com.rms.dao.CategoryDao;
import com.rms.dao.DepartmentDao;
import com.rms.dao.ReservationDao;
import com.rms.dao.ResourceDao;
import com.rms.db.Db;
import com.rms.exception.DataAccessException;
import com.rms.exception.NotFoundException;
import com.rms.exception.ValidationException;
import com.rms.factory.FieldSource;
import com.rms.factory.ResourceFactory;
import com.rms.factory.ResourceFactoryProvider;
import com.rms.model.Resource;
import com.rms.model.ResourceStatus;
import com.rms.model.ResourceType;
import com.rms.model.SessionUser;
import com.rms.search.ResourceSearchService;
import com.rms.search.SearchCriteria;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Resource administration: create, edit, delete, change status. */
public class ResourceService {

    private final ResourceDao resourceDao = new ResourceDao();
    private final ReservationDao reservationDao = new ReservationDao();
    private final DepartmentDao departmentDao = new DepartmentDao();
    private final CategoryDao categoryDao = new CategoryDao();
    private final ResourceSearchService searchService = new ResourceSearchService();
    private final ImageStorageService images;
    private final Clock clock;

    public ResourceService(ImageStorageService images) {
        this(images, Clock.systemDefaultZone());
    }

    public ResourceService(ImageStorageService images, Clock clock) {
        this.images = images;
        this.clock = clock;
    }

    /** Resources the administrator manages (own department, or all for system admins), filtered. */
    public List<Resource> listForAdmin(SessionUser admin, SearchCriteria criteria) {
        Permissions.requireAdmin(admin);
        return searchService.search(criteria, admin);
    }

    public Resource getForAdmin(SessionUser admin, int id) {
        Permissions.requireAdmin(admin);
        Resource resource = Db.withConnection(c -> resourceDao.findById(c, id))
                .orElseThrow(() -> new NotFoundException("Resource not found."));
        Permissions.requireManage(admin, resource.getDepartmentId());
        return resource;
    }

    /**
     * Creates a resource of the given type. The object is built by the
     * {@link ResourceFactory} for that type (Factory Method pattern); the common
     * row and the type-specific row are inserted in one transaction.
     */
    public Resource create(SessionUser admin, ResourceType type, FieldSource form, ImageUpload image) {
        Permissions.requireAdmin(admin);
        if (type == null) {
            throw new ValidationException("Choose a resource type.");
        }
        ResourceFactory<? extends Resource> factory = ResourceFactoryProvider.getFactory(type);
        List<String> errors = new ArrayList<>();
        Resource resource = factory.create(form, errors);

        if (admin.isLabAdmin()) {
            resource.setDepartmentId(admin.getDepartmentId()); // lab admins create resources in their own department
        }
        validateReferences(resource, errors);
        if (resource.getStatus() == ResourceStatus.UNDER_MAINTENANCE) {
            errors.add("Use the maintenance schedule to put a resource under maintenance.");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        Permissions.requireManage(admin, resource.getDepartmentId());
        resource.setCreatedBy(admin.getId());

        String storedImage = (image != null && image.isPresent()) ? images.store(image) : null;
        resource.setImagePath(storedImage);
        try {
            int id = Db.inTransaction(c -> resourceDao.insert(c, resource));
            return Db.withConnection(c -> resourceDao.findById(c, id)).orElseThrow();
        } catch (RuntimeException e) {
            images.delete(storedImage); // keep files and database consistent
            throw translate(e);
        }
    }

    /** Updates a resource; its type cannot change and its status is managed separately. */
    public Resource update(SessionUser admin, int id, FieldSource form, ImageUpload image, boolean removeImage) {
        Resource existing = getForAdmin(admin, id);
        ResourceFactory<? extends Resource> factory = ResourceFactoryProvider.getFactory(existing.getType());
        List<String> errors = new ArrayList<>();
        Resource updated = factory.create(form, errors);
        updated.setId(id);
        updated.setStatus(existing.getStatus());
        updated.setCreatedBy(existing.getCreatedBy());
        if (admin.isLabAdmin()) {
            updated.setDepartmentId(admin.getDepartmentId());
        }
        validateReferences(updated, errors);
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }

        String newImage = (image != null && image.isPresent()) ? images.store(image) : null;
        String oldImage = existing.getImagePath();
        if (newImage != null) {
            updated.setImagePath(newImage);
        } else if (removeImage) {
            updated.setImagePath(null);
        } else {
            updated.setImagePath(oldImage);
        }
        try {
            Db.inTransaction(c -> {
                resourceDao.update(c, updated);
                return null;
            });
        } catch (RuntimeException e) {
            images.delete(newImage);
            throw translate(e);
        }
        if (oldImage != null && !oldImage.equals(updated.getImagePath())) {
            images.delete(oldImage);
        }
        return getForAdmin(admin, id);
    }

    /** Deletes a resource unless it still has upcoming pending/approved reservations. */
    public void delete(SessionUser admin, int id) {
        Resource resource = getForAdmin(admin, id);
        Db.inTransaction(c -> {
            resourceDao.lockForUpdate(c, id); // no new booking can slip in while we check
            int upcoming = reservationDao.countUpcomingActiveByResource(c, id, LocalDateTime.now(clock));
            if (upcoming > 0) {
                throw new ValidationException("\"" + resource.getName() + "\" still has " + upcoming
                        + " upcoming reservation(s). Cancel them first, or deactivate the resource instead.");
            }
            resourceDao.delete(c, id);
            return null;
        });
        images.delete(resource.getImagePath());
    }

    /** Activate / deactivate / mark unavailable. "Under maintenance" is set by the maintenance schedule. */
    public void changeStatus(SessionUser admin, int id, ResourceStatus status) {
        getForAdmin(admin, id);
        if (status == null || !status.isManuallySettable()) {
            throw new ValidationException("Use the maintenance schedule to put a resource under maintenance.");
        }
        Db.inTransaction(c -> {
            resourceDao.lockForUpdate(c, id);
            resourceDao.updateStatus(c, id, status);
            return null;
        });
    }

    private void validateReferences(Resource resource, List<String> errors) {
        if (resource.getDepartmentId() > 0
                && Db.withConnection(c -> departmentDao.findById(c, resource.getDepartmentId())).isEmpty()) {
            errors.add("The selected department does not exist.");
        }
        if (resource.getCategoryId() != null
                && Db.withConnection(c -> categoryDao.findById(c, resource.getCategoryId())).isEmpty()) {
            errors.add("The selected category does not exist.");
        }
    }

    private RuntimeException translate(RuntimeException e) {
        if (e instanceof DataAccessException dae && dae.isConstraintViolation()) {
            String message = String.valueOf(dae.getMessage());
            if (message.contains("uq_equipment_serial")) {
                return new ValidationException("Another piece of equipment already has this serial number.");
            }
            return new ValidationException("The resource could not be saved because some values are not allowed.");
        }
        return e;
    }
}
