package com.rms.filter;

import com.rms.web.Flash;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Cross-site request forgery protection: every POST must carry the secret
 * token stored in the user's session (hidden field {@code _csrf}).
 */
public class CsrfFilter extends HttpFilter {

    public static final String TOKEN_KEY = "csrfToken";
    public static final String PARAM = "_csrf";

    private final SecureRandom random = new SecureRandom();

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        String path = FilterSupport.path(req);
        if (AccessControl.isStatic(path)) {
            chain.doFilter(req, resp);
            return;
        }
        HttpSession session = req.getSession();
        String token = (String) session.getAttribute(TOKEN_KEY);
        if (token == null) {
            byte[] bytes = new byte[32];
            random.nextBytes(bytes);
            token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            session.setAttribute(TOKEN_KEY, token);
        }

        if ("POST".equalsIgnoreCase(req.getMethod())) {
            String sent = req.getParameter(PARAM);
            boolean valid = sent != null && MessageDigest.isEqual(
                    token.getBytes(StandardCharsets.UTF_8), sent.getBytes(StandardCharsets.UTF_8));
            if (!valid) {
                if (path.equals("/login") || path.equals("/register")) {
                    Flash.warning(req, "Your session expired. Please try again.");
                    resp.sendRedirect(req.getContextPath() + path);
                } else {
                    resp.sendError(HttpServletResponse.SC_FORBIDDEN,
                            "The form has expired or is invalid. Please go back, reload the page and try again.");
                }
                return;
            }
        }
        chain.doFilter(req, resp);
    }
}
