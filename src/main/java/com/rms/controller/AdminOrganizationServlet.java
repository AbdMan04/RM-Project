package com.rms.controller;

import com.rms.exception.NotFoundException;
import com.rms.exception.ValidationException;
import com.rms.service.OrganizationService;
import com.rms.web.BaseServlet;
import com.rms.web.Flash;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** System administrator: manage faculties and departments. */
@WebServlet("/admin/organization/*")
public class AdminOrganizationServlet extends BaseServlet {

    private final OrganizationService organizationService = new OrganizationService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!action(req).isEmpty()) {
            throw new NotFoundException("Page not found.");
        }
        req.setAttribute("faculties", organizationService.listFaculties());
        render(req, resp, "admin/organization");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String name = req.getParameter("name");
        try {
            switch (action(req)) {
                case "faculty-add" -> {
                    organizationService.addFaculty(name);
                    Flash.success(req, "Faculty added.");
                }
                case "faculty-update" -> {
                    organizationService.renameFaculty(idParam(req, "id"), name);
                    Flash.success(req, "Faculty renamed.");
                }
                case "faculty-delete" -> {
                    organizationService.deleteFaculty(idParam(req, "id"));
                    Flash.success(req, "Faculty deleted.");
                }
                case "department-add" -> {
                    organizationService.addDepartment(intParam(req, "facultyId"), name);
                    Flash.success(req, "Department added.");
                }
                case "department-update" -> {
                    organizationService.updateDepartment(idParam(req, "id"), intParam(req, "facultyId"), name);
                    Flash.success(req, "Department updated.");
                }
                case "department-delete" -> {
                    organizationService.deleteDepartment(idParam(req, "id"));
                    Flash.success(req, "Department deleted.");
                }
                default -> throw new NotFoundException("Page not found.");
            }
        } catch (ValidationException e) {
            Flash.errors(req, e.getErrors());
        }
        redirect(req, resp, "/admin/organization");
    }
}
