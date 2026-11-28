package com.rms.search;

import com.rms.model.SessionUser;

/**
 * Always-applied strategy that limits results to what the viewer may access:
 * <ul>
 *   <li><b>Student</b>: not inactive, open to all users (not faculty-only),
 *       not restricted to another department, and - for equipment that needs
 *       training - only if the student has been authorized.</li>
 *   <li><b>Faculty</b>: not inactive and not restricted to another department.</li>
 *   <li><b>Lab administrator</b>: resources of their own department (all statuses).</li>
 *   <li><b>System administrator</b>: everything.</li>
 * </ul>
 */
public class AccessScopeStrategy implements SearchStrategy {

    private final SessionUser viewer;

    public AccessScopeStrategy(SessionUser viewer) {
        this.viewer = viewer;
    }

    @Override
    public void apply(SearchQuery query) {
        switch (viewer.getRole()) {
            case STUDENT -> {
                query.where("r.status <> 'INACTIVE'");
                query.where("r.access_level = 'ALL_USERS'");
                query.where("r.own_department_only = FALSE OR r.department_id = ?", viewer.getDepartmentId());
                query.where("se.authorization_required IS NULL OR se.authorization_required = FALSE"
                                + " OR EXISTS (SELECT 1 FROM resource_authorizations ra"
                                + " WHERE ra.resource_id = r.id AND ra.user_id = ?)",
                        viewer.getId());
            }
            case FACULTY -> {
                query.where("r.status <> 'INACTIVE'");
                query.where("r.own_department_only = FALSE OR r.department_id = ?", viewer.getDepartmentId());
            }
            case LAB_ADMIN -> query.where("r.department_id = ?", viewer.getDepartmentId());
            case SYSTEM_ADMIN -> {
                // no restriction
            }
        }
    }

    @Override
    public String describe() {
        return "Resources available to a " + viewer.getRole().getLabel().toLowerCase();
    }
}
