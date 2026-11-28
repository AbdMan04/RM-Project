package com.rms.filter;

import com.rms.model.SessionUser;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/** Role-based access control on URLs (runs after {@link AuthenticationFilter}). */
public class AuthorizationFilter extends HttpFilter {

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        String path = FilterSupport.path(req);
        if (!AccessControl.isPublic(path)) {
            HttpSession session = req.getSession(false);
            SessionUser user = session == null ? null : (SessionUser) session.getAttribute(SessionUser.SESSION_KEY);
            if (user == null || !AccessControl.isAllowed(path, user.getRole())) {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN, "You do not have permission to open this page.");
                return;
            }
        }
        chain.doFilter(req, resp);
    }
}
