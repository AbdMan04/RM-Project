package com.rms.controller;

import com.rms.exception.NotFoundException;
import com.rms.exception.ValidationException;
import com.rms.model.Resource;
import com.rms.model.SessionUser;
import com.rms.model.User;
import com.rms.service.AuthorizationService;
import com.rms.web.BaseServlet;
import com.rms.web.Flash;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

/** Administrators: grant / revoke training authorizations for restricted equipment. */
@WebServlet("/manage/authorizations/*")
public class AuthorizationServlet extends BaseServlet {

    private final AuthorizationService authorizationService = new AuthorizationService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!action(req).isEmpty()) {
            throw new NotFoundException("Page not found.");
        }
        SessionUser admin = currentUser(req);
        List<Resource> equipment = authorizationService.equipmentRequiringAuthorization(admin);
        Integer selectedId = intParam(req, "resourceId");
        Resource selected = equipment.stream()
                .filter(r -> selectedId == null || r.getId() == selectedId)
                .findFirst().orElse(null);
        req.setAttribute("equipment", equipment);
        req.setAttribute("selected", selected);
        if (selected != null) {
            req.setAttribute("authorizations", authorizationService.list(admin, selected.getId()));
        }
        render(req, resp, "manage/authorizations");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser admin = currentUser(req);
        int resourceId = idParam(req, "resourceId");
        try {
            switch (action(req)) {
                case "grant" -> {
                    User student = authorizationService.grant(admin, resourceId, req.getParameter("identifier"));
                    Flash.success(req, student.getFullName() + " is now authorized and can see and reserve this equipment.");
                }
                case "revoke" -> {
                    authorizationService.revoke(admin, resourceId, idParam(req, "userId"));
                    Flash.success(req, "The authorization has been removed.");
                }
                default -> throw new NotFoundException("Page not found.");
            }
        } catch (ValidationException e) {
            Flash.errors(req, e.getErrors());
        }
        redirect(req, resp, "/manage/authorizations?resourceId=" + resourceId);
    }
}
