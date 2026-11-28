package com.rms.filter;

import jakarta.servlet.http.HttpServletRequest;

final class FilterSupport {

    private FilterSupport() {
    }

    /**
     * Path inside the application, built from the container-decoded and
     * normalised servlet path (so tricks like {@code /x/..;/admin} do not
     * bypass the rules).
     */
    static String path(HttpServletRequest request) {
        String servletPath = request.getServletPath();
        String pathInfo = request.getPathInfo();
        return (servletPath == null ? "" : servletPath) + (pathInfo == null ? "" : pathInfo);
    }
}
