package com.rms.controller;

import com.rms.exception.ValidationException;
import com.rms.model.SessionUser;
import com.rms.model.User;
import com.rms.service.OrganizationService;
import com.rms.service.UserService;
import com.rms.web.BaseServlet;
import com.rms.web.Flash;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** View and update the signed-in user's own profile and password. */
@WebServlet("/profile")
public class ProfileServlet extends BaseServlet {

    private final UserService userService = new UserService();
    private final OrganizationService organizationService = new OrganizationService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser current = currentUser(req);
        req.setAttribute("user", userService.getById(current.getId()));
        req.setAttribute("faculties", organizationService.listFaculties());
        render(req, resp, "profile");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser current = currentUser(req);
        try {
            if ("password".equals(req.getParameter("action"))) {
                userService.changePassword(current.getId(), req.getParameter("currentPassword"),
                        req.getParameter("newPassword"), req.getParameter("confirmPassword"));
                Flash.success(req, "Your password has been changed.");
            } else {
                User updated = userService.updateProfile(current, req.getParameter("fullName"),
                        intParam(req, "facultyId"), intParam(req, "departmentId"));
                req.getSession().setAttribute(SessionUser.SESSION_KEY, SessionUser.from(updated));
                Flash.success(req, "Your profile has been updated.");
            }
        } catch (ValidationException e) {
            Flash.errors(req, e.getErrors());
        }
        redirect(req, resp, "/profile");
    }
}
