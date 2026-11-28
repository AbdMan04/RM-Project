package com.rms.controller;

import com.rms.exception.AuthenticationException;
import com.rms.model.SessionUser;
import com.rms.model.User;
import com.rms.service.AuthService;
import com.rms.service.SettingsService;
import com.rms.web.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/** Login with university e-mail and password. */
@WebServlet("/login")
public class LoginServlet extends BaseServlet {

    private final AuthService authService = new AuthService();
    private final SettingsService settings = new SettingsService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (currentUser(req) != null) {
            redirect(req, resp, "/dashboard");
            return;
        }
        if (req.getParameter("blocked") != null) {
            req.setAttribute("error", "Your session was ended because your account was blocked or removed.");
        } else if (req.getParameter("expired") != null) {
            req.setAttribute("info", "Your session has expired. Please sign in again.");
        } else if (req.getParameter("loggedOut") != null) {
            req.setAttribute("info", "You have been signed out.");
        }
        render(req, resp, "auth/login");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String email = req.getParameter("email");
        String password = req.getParameter("password");
        String next = req.getParameter("next");
        try {
            User user = authService.authenticate(email, password);

            // new session id after login (prevents session fixation); keep the CSRF token
            HttpSession session = req.getSession();
            req.changeSessionId();
            session.setAttribute(SessionUser.SESSION_KEY, SessionUser.from(user));
            session.setMaxInactiveInterval(settings.getInt(SettingsService.SESSION_TIMEOUT_MINUTES) * 60);

            redirect(req, resp, isSafeLocalPath(next) ? next : "/dashboard");
        } catch (AuthenticationException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("email", email);
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            render(req, resp, "auth/login");
        }
    }
}
