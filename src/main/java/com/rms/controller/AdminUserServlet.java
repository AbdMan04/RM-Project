package com.rms.controller;

import com.rms.exception.NotFoundException;
import com.rms.exception.ValidationException;
import com.rms.model.Role;
import com.rms.model.SessionUser;
import com.rms.model.User;
import com.rms.model.UserStatus;
import com.rms.service.OrganizationService;
import com.rms.service.UserForm;
import com.rms.service.UserService;
import com.rms.util.Validator;
import com.rms.web.BaseServlet;
import com.rms.web.Flash;
import com.rms.web.RequestFieldSource;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/** System administrator: view, create, edit, block / unblock and delete users. */
@WebServlet("/admin/users/*")
public class AdminUserServlet extends BaseServlet {

    private final UserService userService = new UserService();
    private final OrganizationService organizationService = new OrganizationService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        switch (action(req)) {
            case "" -> list(req, resp);
            case "new" -> showForm(req, resp, new HashMap<>(), null);
            case "edit" -> {
                User user = userService.getById(idParam(req, "id"));
                showForm(req, resp, toForm(user), user);
            }
            default -> throw new NotFoundException("Page not found.");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser admin = currentUser(req);
        String action = action(req);
        try {
            switch (action) {
                case "new" -> {
                    User created = userService.createByAdmin(admin, formFrom(req));
                    Flash.success(req, "The account of " + created.getFullName() + " has been created.");
                    redirect(req, resp, "/admin/users");
                }
                case "edit" -> {
                    User updated = userService.updateByAdmin(admin, idParam(req, "id"), formFrom(req));
                    Flash.success(req, "The account of " + updated.getFullName() + " has been updated.");
                    redirect(req, resp, "/admin/users");
                }
                case "block" -> {
                    userService.setBlocked(admin, idParam(req, "id"), true);
                    Flash.success(req, "The account has been blocked. The user is signed out immediately.");
                    redirectBack(req, resp, "/admin/users");
                }
                case "unblock" -> {
                    userService.setBlocked(admin, idParam(req, "id"), false);
                    Flash.success(req, "The account has been unblocked.");
                    redirectBack(req, resp, "/admin/users");
                }
                case "delete" -> {
                    userService.delete(admin, idParam(req, "id"));
                    Flash.success(req, "The account and its reservations have been deleted.");
                    redirectBack(req, resp, "/admin/users");
                }
                default -> throw new NotFoundException("Page not found.");
            }
        } catch (ValidationException e) {
            if (action.equals("new") || action.equals("edit")) {
                req.setAttribute("errors", e.getErrors());
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                User existing = action.equals("edit") ? userService.getById(idParam(req, "id")) : null;
                showForm(req, resp, RequestFieldSource.asMap(req), existing);
            } else {
                Flash.errors(req, e.getErrors());
                redirectBack(req, resp, "/admin/users");
            }
        }
    }

    private void list(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Role role = Validator.parseEnum(Role.class, req.getParameter("role"));
        UserStatus status = Validator.parseEnum(UserStatus.class, req.getParameter("status"));
        req.setAttribute("users", userService.search(param(req, "q"), role, status));
        req.setAttribute("roles", Role.values());
        req.setAttribute("userStatuses", UserStatus.values());
        req.setAttribute("roleCounts", userService.countByRole());
        req.setAttribute("currentUrl", "/admin/users" + (req.getQueryString() == null ? "" : "?" + req.getQueryString()));
        render(req, resp, "admin/users");
    }

    private void showForm(HttpServletRequest req, HttpServletResponse resp, Map<String, String> form, User existing)
            throws ServletException, IOException {
        req.setAttribute("form", form);
        req.setAttribute("editUser", existing);
        req.setAttribute("roles", Role.values());
        req.setAttribute("faculties", organizationService.listFaculties());
        render(req, resp, "admin/user-form");
    }

    private UserForm formFrom(HttpServletRequest req) {
        return new UserForm(req.getParameter("fullName"), req.getParameter("email"), req.getParameter("universityId"),
                intParam(req, "facultyId"), intParam(req, "departmentId"), req.getParameter("role"),
                req.getParameter("password"));
    }

    private Map<String, String> toForm(User u) {
        Map<String, String> f = new HashMap<>();
        f.put("fullName", u.getFullName());
        f.put("email", u.getEmail());
        f.put("universityId", u.getUniversityId());
        f.put("facultyId", String.valueOf(u.getFacultyId()));
        f.put("departmentId", String.valueOf(u.getDepartmentId()));
        f.put("role", u.getRole().name());
        return f;
    }
}
