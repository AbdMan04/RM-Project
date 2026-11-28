package com.rms.controller;

import com.rms.exception.ValidationException;
import com.rms.model.Role;
import com.rms.service.AuthService;
import com.rms.service.OrganizationService;
import com.rms.service.SettingsService;
import com.rms.web.BaseServlet;
import com.rms.web.Flash;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

/** Self-registration for students and faculty members. */
@WebServlet("/register")
public class RegisterServlet extends BaseServlet {

    private final AuthService authService = new AuthService();
    private final OrganizationService organizationService = new OrganizationService();
    private final SettingsService settings = new SettingsService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (currentUser(req) != null) {
            redirect(req, resp, "/dashboard");
            return;
        }
        show(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            authService.register(req.getParameter("fullName"), req.getParameter("email"),
                    req.getParameter("password"), req.getParameter("confirmPassword"),
                    intParam(req, "facultyId"), intParam(req, "departmentId"),
                    req.getParameter("universityId"), req.getParameter("role"));
            Flash.success(req, "Your account has been created. You can sign in now.");
            redirect(req, resp, "/login");
        } catch (ValidationException e) {
            req.setAttribute("errors", e.getErrors());
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            show(req, resp);
        }
    }

    private void show(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("faculties", organizationService.listFaculties());
        req.setAttribute("roles", List.of(Role.STUDENT, Role.FACULTY));
        req.setAttribute("emailDomain", settings.get(SettingsService.EMAIL_DOMAIN));
        render(req, resp, "auth/register");
    }
}
