package com.rms.controller;

import com.rms.model.SessionUser;
import com.rms.service.DashboardService;
import com.rms.web.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;

/** Role-specific home page. */
@WebServlet("/dashboard")
public class DashboardServlet extends BaseServlet {

    private final DashboardService dashboardService = new DashboardService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser user = currentUser(req);
        Map<String, Object> model = user.isAdmin()
                ? dashboardService.forAdmin(user)
                : dashboardService.forRequester(user);
        model.forEach(req::setAttribute);
        render(req, resp, "dashboard");
    }
}
