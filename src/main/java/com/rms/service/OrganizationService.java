package com.rms.service;

import com.rms.dao.CategoryDao;
import com.rms.dao.DepartmentDao;
import com.rms.dao.FacultyDao;
import com.rms.db.Db;
import com.rms.db.SqlWork;
import com.rms.exception.DataAccessException;
import com.rms.exception.NotFoundException;
import com.rms.exception.ValidationException;
import com.rms.model.Department;
import com.rms.model.Faculty;
import com.rms.model.ResourceCategory;
import com.rms.util.Validator;

import java.util.List;
import java.util.Optional;

/** Faculties, departments and resource categories (system administrator). */
public class OrganizationService {

    private final FacultyDao facultyDao = new FacultyDao();
    private final DepartmentDao departmentDao = new DepartmentDao();
    private final CategoryDao categoryDao = new CategoryDao();

    public List<Faculty> listFaculties() {
        return Db.withConnection(facultyDao::findAllWithDepartments);
    }

    public List<Department> listDepartments() {
        return Db.withConnection(departmentDao::findAll);
    }

    public Optional<Department> findDepartment(int id) {
        return Db.withConnection(c -> departmentDao.findById(c, id));
    }

    public List<ResourceCategory> listCategories() {
        return Db.withConnection(categoryDao::findAll);
    }

    public Optional<ResourceCategory> findCategory(int id) {
        return Db.withConnection(c -> categoryDao.findById(c, id));
    }

    // --------------------------------------------------------------- faculties

    public void addFaculty(String name) {
        String n = requireName(name, "Faculty name", 120);
        write(c -> {
            facultyDao.insert(c, n);
            return 1;
        }, "A faculty with this name already exists.");
    }

    public void renameFaculty(int id, String name) {
        String n = requireName(name, "Faculty name", 120);
        expectOne(write(c -> facultyDao.rename(c, id, n), "A faculty with this name already exists."), "Faculty");
    }

    public void deleteFaculty(int id) {
        expectOne(write(c -> facultyDao.delete(c, id),
                "This faculty still has departments. Delete or move its departments first."), "Faculty");
    }

    // ------------------------------------------------------------- departments

    public void addDepartment(Integer facultyId, String name) {
        String n = requireName(name, "Department name", 120);
        if (facultyId == null) {
            throw new ValidationException("Choose the faculty of the department.");
        }
        write(c -> {
            departmentDao.insert(c, facultyId, n);
            return 1;
        }, "This faculty already has a department with that name.");
    }

    public void updateDepartment(int id, Integer facultyId, String name) {
        String n = requireName(name, "Department name", 120);
        if (facultyId == null) {
            throw new ValidationException("Choose the faculty of the department.");
        }
        expectOne(write(c -> departmentDao.update(c, id, facultyId, n),
                "This faculty already has a department with that name."), "Department");
    }

    public void deleteDepartment(int id) {
        expectOne(write(c -> departmentDao.delete(c, id),
                "This department still has users or resources. Move them to another department first."), "Department");
    }

    // -------------------------------------------------------------- categories

    public void addCategory(String name, String description) {
        String n = requireName(name, "Category name", 80);
        String d = optionalText(description, 255);
        write(c -> {
            categoryDao.insert(c, n, d);
            return 1;
        }, "A category with this name already exists.");
    }

    public void updateCategory(int id, String name, String description) {
        String n = requireName(name, "Category name", 80);
        String d = optionalText(description, 255);
        expectOne(write(c -> categoryDao.update(c, id, n, d), "A category with this name already exists."), "Category");
    }

    /** Resources in the category keep existing; their category is cleared. */
    public void deleteCategory(int id) {
        expectOne(write(c -> categoryDao.delete(c, id), "The category could not be deleted."), "Category");
    }

    // ------------------------------------------------------------------ helpers

    private int write(SqlWork<Integer> work, String constraintMessage) {
        try {
            return Db.inTransaction(work);
        } catch (DataAccessException e) {
            if (e.isConstraintViolation()) {
                throw new ValidationException(constraintMessage);
            }
            throw e;
        }
    }

    private void expectOne(int updatedRows, String what) {
        if (updatedRows == 0) {
            throw new NotFoundException(what + " not found.");
        }
    }

    private String requireName(String value, String label, int max) {
        String v = Validator.clean(value);
        if (v == null) {
            throw new ValidationException(label + " is required.");
        }
        if (v.length() > max) {
            throw new ValidationException(label + " must be at most " + max + " characters.");
        }
        return v;
    }

    private String optionalText(String value, int max) {
        String v = Validator.clean(value);
        if (v != null && v.length() > max) {
            throw new ValidationException("Description must be at most " + max + " characters.");
        }
        return v;
    }
}
