package com.rms.controller;

import com.rms.exception.ValidationException;
import com.rms.model.SystemSetting;
import com.rms.service.SettingsService;
import com.rms.web.AppContextListener;
import com.rms.web.BaseServlet;
import com.rms.web.Flash;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/** System administrator: system-wide settings. */
@WebServlet("/admin/settings")
public class AdminSettingsServlet extends BaseServlet {

    private final SettingsService settingsService = new SettingsService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("settings", settingsService.findAll());
        render(req, resp, "admin/settings");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Map<String, String> values = new HashMap<>();
        for (SystemSetting s : settingsService.findAll()) {
            values.put(s.getKey(), req.getParameter(s.getKey()));
        }
        try {
            settingsService.update(values);
            AppContextListener.refreshSystemName(getServletContext());
            Flash.success(req, "Settings saved.");
        } catch (ValidationException e) {
            Flash.errors(req, e.getErrors());
        }
        redirect(req, resp, "/admin/settings");
    }
}
