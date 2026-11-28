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

/** System administrator: manage resource categories. */
@WebServlet("/admin/categories/*")
public class AdminCategoryServlet extends BaseServlet {

    private final OrganizationService organizationService = new OrganizationService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!action(req).isEmpty()) {
            throw new NotFoundException("Page not found.");
        }
        req.setAttribute("categories", organizationService.listCategories());
        render(req, resp, "admin/categories");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String name = req.getParameter("name");
        String description = req.getParameter("description");
        try {
            switch (action(req)) {
                case "add" -> {
                    organizationService.addCategory(name, description);
                    Flash.success(req, "Category added.");
                }
                case "update" -> {
                    organizationService.updateCategory(idParam(req, "id"), name, description);
                    Flash.success(req, "Category updated.");
                }
                case "delete" -> {
                    organizationService.deleteCategory(idParam(req, "id"));
                    Flash.success(req, "Category deleted. Its resources now have no category.");
                }
                default -> throw new NotFoundException("Page not found.");
            }
        } catch (ValidationException e) {
            Flash.errors(req, e.getErrors());
        }
        redirect(req, resp, "/admin/categories");
    }
}
