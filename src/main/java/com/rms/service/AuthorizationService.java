package com.rms.service;

import com.rms.dao.AuthorizationDao;
import com.rms.dao.ResourceDao;
import com.rms.dao.UserDao;
import com.rms.db.Db;
import com.rms.exception.NotFoundException;
import com.rms.exception.ValidationException;
import com.rms.model.Resource;
import com.rms.model.ResourceAuthorization;
import com.rms.model.ResourceType;
import com.rms.model.Role;
import com.rms.model.SessionUser;
import com.rms.model.User;
import com.rms.search.AccessScopeStrategy;
import com.rms.search.CompositeSearchStrategy;
import com.rms.search.ResourceSearchService;
import com.rms.search.TypeSearchStrategy;
import com.rms.util.Validator;

import java.util.List;

/**
 * Training authorizations: equipment marked "authorization required" is only
 * visible to students a laboratory administrator has authorized.
 */
public class AuthorizationService {

    private final AuthorizationDao authorizationDao = new AuthorizationDao();
    private final ResourceDao resourceDao = new ResourceDao();
    private final UserDao userDao = new UserDao();
    private final ResourceSearchService searchService = new ResourceSearchService();

    /** Equipment requiring authorization that the administrator manages. */
    public List<Resource> equipmentRequiringAuthorization(SessionUser admin) {
        Permissions.requireAdmin(admin);
        CompositeSearchStrategy strategy = new CompositeSearchStrategy()
                .add(new AccessScopeStrategy(admin))
                .add(new TypeSearchStrategy(ResourceType.SCIENTIFIC_EQUIPMENT));
        return searchService.search(strategy).stream().filter(Resource::isAuthorizationRequired).toList();
    }

    public List<ResourceAuthorization> list(SessionUser admin, int resourceId) {
        requireManagedEquipment(admin, resourceId);
        return Db.withConnection(c -> authorizationDao.findByResource(c, resourceId));
    }

    /** Authorizes a student identified by e-mail or university ID. */
    public User grant(SessionUser admin, int resourceId, String identifier) {
        requireManagedEquipment(admin, resourceId);
        String id = Validator.clean(identifier);
        if (id == null) {
            throw new ValidationException("Enter the student's e-mail or university ID.");
        }
        User student = Db.withConnection(c -> userDao.findByEmailOrUniversityId(c, id.toLowerCase().contains("@") ? id.toLowerCase() : id))
                .orElseThrow(() -> new ValidationException("No user found with that e-mail or university ID."));
        if (student.getRole() != Role.STUDENT) {
            throw new ValidationException(student.getFullName() + " is not a student. Only students need an authorization.");
        }
        Db.withConnection(c -> {
            authorizationDao.grant(c, student.getId(), resourceId, admin.getId());
            return null;
        });
        return student;
    }

    public void revoke(SessionUser admin, int resourceId, int userId) {
        requireManagedEquipment(admin, resourceId);
        int removed = Db.withConnection(c -> authorizationDao.revoke(c, userId, resourceId));
        if (removed == 0) {
            throw new NotFoundException("Authorization not found.");
        }
    }

    private Resource requireManagedEquipment(SessionUser admin, int resourceId) {
        Permissions.requireAdmin(admin);
        Resource resource = Db.withConnection(c -> resourceDao.findById(c, resourceId))
                .orElseThrow(() -> new NotFoundException("Resource not found."));
        Permissions.requireManage(admin, resource.getDepartmentId());
        if (!resource.isAuthorizationRequired()) {
            throw new ValidationException("\"" + resource.getName() + "\" does not require an authorization.");
        }
        return resource;
    }
}
