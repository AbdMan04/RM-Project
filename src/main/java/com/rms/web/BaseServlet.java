package com.rms.web;

import com.rms.exception.AccessDeniedException;
import com.rms.exception.NotFoundException;
import com.rms.model.SessionUser;
import com.rms.util.Validator;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/** Common controller helpers: rendering views, redirects, parameters, error mapping. */
public abstract class BaseServlet extends HttpServlet {

    private static final String VIEW_PREFIX = "/WEB-INF/views/";

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            super.service(req, resp);
        } catch (NotFoundException e) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, e.getMessage());
        } catch (AccessDeniedException e) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, e.getMessage());
        }
    }

    protected SessionUser currentUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return session == null ? null : (SessionUser) session.getAttribute(SessionUser.SESSION_KEY);
    }

    /** Forwards to {@code /WEB-INF/views/<view>.jsp} (views cannot be opened directly by URL). */
    protected void render(HttpServletRequest req, HttpServletResponse resp, String view)
            throws ServletException, IOException {
        req.getRequestDispatcher(VIEW_PREFIX + view + ".jsp").forward(req, resp);
    }

    protected void redirect(HttpServletRequest req, HttpServletResponse resp, String path) throws IOException {
        resp.sendRedirect(req.getContextPath() + path);
    }

    /** Redirects to the {@code returnTo} parameter when it is a safe local path, else to the fallback. */
    protected void redirectBack(HttpServletRequest req, HttpServletResponse resp, String fallback) throws IOException {
        String returnTo = req.getParameter("returnTo");
        redirect(req, resp, isSafeLocalPath(returnTo) ? returnTo : fallback);
    }

    /** Only paths inside this application (prevents open redirects). */
    protected static boolean isSafeLocalPath(String path) {
        return path != null && path.startsWith("/") && !path.startsWith("//") && !path.contains("\\")
                && !path.contains("\r") && !path.contains("\n");
    }

    /** The sub-path after the servlet mapping: "" for the root, "edit" for /edit. */
    protected String action(HttpServletRequest req) {
        String info = req.getPathInfo();
        if (info == null || info.equals("/")) {
            return "";
        }
        String a = info.startsWith("/") ? info.substring(1) : info;
        return a.endsWith("/") ? a.substring(0, a.length() - 1) : a;
    }

    protected String param(HttpServletRequest req, String name) {
        return Validator.clean(req.getParameter(name));
    }

    protected Integer intParam(HttpServletRequest req, String name) {
        return Validator.parseInt(req.getParameter(name));
    }

    /** A required numeric id; a missing or malformed id is answered with 404. */
    protected int idParam(HttpServletRequest req, String name) {
        Integer id = intParam(req, name);
        if (id == null) {
            throw new NotFoundException("Missing or invalid " + name + ".");
        }
        return id;
    }
}
