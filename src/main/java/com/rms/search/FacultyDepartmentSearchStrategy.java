package com.rms.search;

/** Resource belongs to the given faculty and/or department. */
public class FacultyDepartmentSearchStrategy implements SearchStrategy {

    private final Integer facultyId;
    private final Integer departmentId;
    private final String label;

    /**
     * @param facultyId    faculty filter, or {@code null}
     * @param departmentId department filter, or {@code null}
     * @param label        display name of the selection (e.g. "Chemistry")
     */
    public FacultyDepartmentSearchStrategy(Integer facultyId, Integer departmentId, String label) {
        if (facultyId == null && departmentId == null) {
            throw new IllegalArgumentException("A faculty or a department is required");
        }
        this.facultyId = facultyId;
        this.departmentId = departmentId;
        this.label = label;
    }

    @Override
    public void apply(SearchQuery query) {
        if (departmentId != null) {
            query.where("r.department_id = ?", departmentId);
        } else {
            query.where("d.faculty_id = ?", facultyId);
        }
    }

    @Override
    public String describe() {
        return (departmentId != null ? "Department: " : "Faculty: ") + label;
    }
}
