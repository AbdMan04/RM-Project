package com.rms.service;

import com.rms.dao.DepartmentDao;
import com.rms.dao.UserDao;
import com.rms.db.Db;
import com.rms.exception.DataAccessException;
import com.rms.exception.NotFoundException;
import com.rms.exception.ValidationException;
import com.rms.model.Department;
import com.rms.model.Role;
import com.rms.model.SessionUser;
import com.rms.model.User;
import com.rms.model.UserStatus;
import com.rms.util.PasswordHasher;
import com.rms.util.Validator;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Profiles (own account) and user administration (system administrator). */
public class UserService {

    private final UserDao userDao = new UserDao();
    private final DepartmentDao departmentDao = new DepartmentDao();

    public Optional<User> findById(int id) {
        return Db.withConnection(c -> userDao.findById(c, id));
    }

    public User getById(int id) {
        return findById(id).orElseThrow(() -> new NotFoundException("User not found."));
    }

    // ------------------------------------------------------------ own profile

    public User updateProfile(SessionUser current, String fullName, Integer facultyId, Integer departmentId) {
        List<String> errors = new ArrayList<>();
        String name = Validator.clean(fullName);
        Validator.checkFullName(name, errors);
        checkDepartment(facultyId, departmentId, errors);
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        return Db.inTransaction(c -> {
            userDao.updateProfile(c, current.getId(), name, departmentId);
            return userDao.findById(c, current.getId()).orElseThrow();
        });
    }

    public void changePassword(int userId, String currentPassword, String newPassword, String confirmPassword) {
        User user = getById(userId);
        List<String> errors = new ArrayList<>();
        if (!PasswordHasher.verify(currentPassword, user.getPasswordHash())) {
            errors.add("Your current password is incorrect.");
        }
        Validator.checkPassword(newPassword, errors);
        if (newPassword != null && !newPassword.equals(confirmPassword)) {
            errors.add("The new passwords do not match.");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        String hash = PasswordHasher.hash(newPassword);
        Db.withConnection(c -> {
            userDao.updatePassword(c, userId, hash);
            return null;
        });
    }

    // ------------------------------------------------------- administration

    public List<User> search(String text, Role role, UserStatus status) {
        return Db.withConnection(c -> userDao.search(c, text, role, status));
    }

    public Map<Role, Integer> countByRole() {
        return Db.withConnection(userDao::countByRole);
    }

    public int countBlocked() {
        return Db.withConnection(c -> userDao.countByStatus(c, UserStatus.BLOCKED));
    }

    public void setBlocked(SessionUser admin, int userId, boolean blocked) {
        Permissions.requireSystemAdmin(admin);
        if (admin.getId() == userId) {
            throw new ValidationException("You cannot block your own account.");
        }
        Db.inTransaction(c -> {
            User target = userDao.findById(c, userId).orElseThrow(() -> new NotFoundException("User not found."));
            if (blocked && target.getRole() == Role.SYSTEM_ADMIN && userDao.countActiveSystemAdmins(c) <= 1) {
                throw new ValidationException("At least one active system administrator is required.");
            }
            userDao.updateStatus(c, userId, blocked ? UserStatus.BLOCKED : UserStatus.ACTIVE);
            return null;
        });
    }

    public void delete(SessionUser admin, int userId) {
        Permissions.requireSystemAdmin(admin);
        if (admin.getId() == userId) {
            throw new ValidationException("You cannot delete your own account.");
        }
        Db.inTransaction(c -> {
            User target = userDao.findById(c, userId).orElseThrow(() -> new NotFoundException("User not found."));
            if (target.getRole() == Role.SYSTEM_ADMIN && target.getStatus() == UserStatus.ACTIVE
                    && userDao.countActiveSystemAdmins(c) <= 1) {
                throw new ValidationException("The last system administrator cannot be deleted.");
            }
            userDao.delete(c, userId);
            return null;
        });
    }

    public User createByAdmin(SessionUser admin, UserForm form) {
        Permissions.requireSystemAdmin(admin);
        User user = validateAdminForm(form, true);
        user.setStatus(UserStatus.ACTIVE);
        user.setPasswordHash(PasswordHasher.hash(form.password()));
        return saveUnique(user, null);
    }

    public User updateByAdmin(SessionUser admin, int userId, UserForm form) {
        Permissions.requireSystemAdmin(admin);
        getById(userId);
        boolean changePassword = form.password() != null && !form.password().isEmpty();
        User user = validateAdminForm(form, changePassword);
        user.setId(userId);
        if (admin.getId() == userId && user.getRole() != Role.SYSTEM_ADMIN) {
            throw new ValidationException("You cannot remove your own system administrator role.");
        }
        User saved = saveUnique(user, userId);
        if (changePassword) {
            String hash = PasswordHasher.hash(form.password());
            Db.withConnection(c -> {
                userDao.updatePassword(c, userId, hash);
                return null;
            });
        }
        return saved;
    }

    private User validateAdminForm(UserForm form, boolean passwordRequired) {
        List<String> errors = new ArrayList<>();
        String name = Validator.clean(form.fullName());
        String mail = Validator.normalizeEmail(form.email());
        String uniId = Validator.clean(form.universityId());
        Validator.checkFullName(name, errors);
        Validator.checkEmail(mail, errors);
        Validator.checkUniversityId(uniId, errors);
        if (passwordRequired) {
            Validator.checkPassword(form.password(), errors);
        }
        Role role = Validator.parseEnum(Role.class, form.role());
        if (role == null) {
            errors.add("Choose a role.");
        }
        checkDepartment(form.facultyId(), form.departmentId(), errors);
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        User user = new User();
        user.setFullName(name);
        user.setEmail(mail);
        user.setUniversityId(uniId);
        user.setDepartmentId(form.departmentId());
        user.setRole(role);
        return user;
    }

    private User saveUnique(User user, Integer existingId) {
        try {
            return Db.inTransaction(c -> {
                List<String> duplicates = new ArrayList<>();
                if (userDao.emailExists(c, user.getEmail(), existingId)) {
                    duplicates.add("Another account already uses this e-mail.");
                }
                if (userDao.universityIdExists(c, user.getUniversityId(), existingId)) {
                    duplicates.add("Another account already uses this university ID.");
                }
                if (!duplicates.isEmpty()) {
                    throw new ValidationException(duplicates);
                }
                int id;
                if (existingId == null) {
                    id = userDao.insert(c, user);
                } else {
                    userDao.updateByAdmin(c, user);
                    id = existingId;
                }
                return userDao.findById(c, id).orElseThrow();
            });
        } catch (DataAccessException e) {
            if (e.isConstraintViolation()) {
                throw new ValidationException("Another account already uses this e-mail or university ID.");
            }
            throw e;
        }
    }

    private void checkDepartment(Integer facultyId, Integer departmentId, List<String> errors) {
        if (facultyId == null) {
            errors.add("Faculty is required.");
        }
        if (departmentId == null) {
            errors.add("Department is required.");
            return;
        }
        Optional<Department> dept = Db.withConnection(c -> departmentDao.findById(c, departmentId));
        if (dept.isEmpty()) {
            errors.add("The selected department does not exist.");
        } else if (facultyId != null && dept.get().getFacultyId() != facultyId) {
            errors.add("The selected department does not belong to the selected faculty.");
        }
    }
}
