package com.rms.service;

import com.rms.dao.DepartmentDao;
import com.rms.dao.UserDao;
import com.rms.db.Db;
import com.rms.exception.AuthenticationException;
import com.rms.exception.DataAccessException;
import com.rms.exception.ValidationException;
import com.rms.model.Department;
import com.rms.model.Role;
import com.rms.model.User;
import com.rms.model.UserStatus;
import com.rms.util.PasswordHasher;
import com.rms.util.Validator;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Registration and login. */
public class AuthService {

    private final UserDao userDao = new UserDao();
    private final DepartmentDao departmentDao = new DepartmentDao();
    private final SettingsService settings = new SettingsService();

    /** Self-registration of a student or faculty member. */
    public User register(String fullName, String email, String password, String confirmPassword,
                         Integer facultyId, Integer departmentId, String universityId, String roleValue) {
        List<String> errors = new ArrayList<>();
        String name = Validator.clean(fullName);
        String mail = Validator.normalizeEmail(email);
        String uniId = Validator.clean(universityId);

        Validator.checkFullName(name, errors);
        Validator.checkEmail(mail, errors);
        String domain = settings.get(SettingsService.EMAIL_DOMAIN);
        if (mail != null && Validator.isValidEmail(mail) && domain != null && !domain.isBlank()
                && !mail.endsWith("@" + domain.trim().toLowerCase())) {
            errors.add("Please use your university e-mail address (ending with @" + domain.trim() + ").");
        }
        Validator.checkPassword(password, errors);
        if (password != null && !password.equals(confirmPassword)) {
            errors.add("The two passwords do not match.");
        }
        Validator.checkUniversityId(uniId, errors);

        Role role = Validator.parseEnum(Role.class, roleValue);
        if (role == null || !role.isSelfRegistrable()) {
            errors.add("Choose whether you are a student or a faculty member.");
        }

        if (facultyId == null) {
            errors.add("Faculty is required.");
        }
        if (departmentId == null) {
            errors.add("Department is required.");
        } else {
            Optional<Department> dept = Db.withConnection(c -> departmentDao.findById(c, departmentId));
            if (dept.isEmpty()) {
                errors.add("The selected department does not exist.");
            } else if (facultyId != null && dept.get().getFacultyId() != facultyId) {
                errors.add("The selected department does not belong to the selected faculty.");
            }
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }

        User user = new User();
        user.setFullName(name);
        user.setEmail(mail);
        user.setUniversityId(uniId);
        user.setDepartmentId(departmentId);
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        user.setPasswordHash(PasswordHasher.hash(password));

        try {
            return Db.inTransaction(c -> {
                List<String> duplicates = new ArrayList<>();
                if (userDao.emailExists(c, mail, null)) {
                    duplicates.add("An account with this e-mail already exists.");
                }
                if (userDao.universityIdExists(c, uniId, null)) {
                    duplicates.add("An account with this university ID already exists.");
                }
                if (!duplicates.isEmpty()) {
                    throw new ValidationException(duplicates);
                }
                int id = userDao.insert(c, user);
                return userDao.findById(c, id).orElseThrow();
            });
        } catch (DataAccessException e) {
            if (e.isConstraintViolation()) { // two registrations with the same e-mail at the same moment
                throw new ValidationException("An account with this e-mail or university ID already exists.");
            }
            throw e;
        }
    }

    /** Checks the credentials; returns the user or throws {@link AuthenticationException}. */
    public User authenticate(String email, String password) {
        String mail = Validator.normalizeEmail(email);
        if (mail == null || password == null || password.isEmpty()) {
            throw new AuthenticationException("Enter your e-mail and password.");
        }
        Optional<User> found = Db.withConnection(c -> userDao.findByEmail(c, mail));
        if (found.isEmpty()) {
            PasswordHasher.simulateVerify(password);
            throw new AuthenticationException("Invalid e-mail or password.");
        }
        User user = found.get();
        if (!PasswordHasher.verify(password, user.getPasswordHash())) {
            throw new AuthenticationException("Invalid e-mail or password.");
        }
        if (user.isBlocked()) {
            throw new AuthenticationException("Your account has been blocked. Please contact the system administrator.");
        }
        return user;
    }
}
