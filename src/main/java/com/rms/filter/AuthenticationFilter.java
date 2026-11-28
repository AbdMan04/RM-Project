package com.rms.filter;

import com.rms.dao.UserDao;
import com.rms.db.Db;
import com.rms.model.SessionUser;
import com.rms.model.User;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * Session management: every protected page requires an authenticated
 * {@link HttpSession} holding the {@link SessionUser}. The account is
 * re-checked on each request, so a user who is blocked or deleted by an
 * administrator is signed out immediately, and role changes take effect
 * without signing in again.
 */
public class AuthenticationFilter extends HttpFilter {

    private final UserDao userDao = new UserDao();

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        String path = FilterSupport.path(req);
        if (AccessControl.isPublic(path)) {
            chain.doFilter(req, resp);
            return;
        }

        HttpSession session = req.getSession(false);
        SessionUser user = session == null ? null : (SessionUser) session.getAttribute(SessionUser.SESSION_KEY);
        if (user == null) {
            String target = "/login";
            if ("GET".equals(req.getMethod())) {
                String next = path + (req.getQueryString() == null ? "" : "?" + req.getQueryString());
                target += "?next=" + URLEncoder.encode(next, StandardCharsets.UTF_8);
            } else {
                target += "?expired=1";
            }
            resp.sendRedirect(req.getContextPath() + target);
            return;
        }

        Optional<User> fresh = Db.withConnection(c -> userDao.findById(c, user.getId()));
        if (fresh.isEmpty() || fresh.get().isBlocked()) {
            session.invalidate();
            resp.sendRedirect(req.getContextPath() + "/login?blocked=1");
            return;
        }
        User u = fresh.get();
        if (u.getRole() != user.getRole() || u.getDepartmentId() != user.getDepartmentId()
                || !u.getFullName().equals(user.getFullName())) {
            session.setAttribute(SessionUser.SESSION_KEY, SessionUser.from(u));
        }

        // protected pages must not be served from the browser cache after logout
        resp.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
        resp.setHeader("Pragma", "no-cache");
        resp.setDateHeader("Expires", 0);
        chain.doFilter(req, resp);
    }
}
