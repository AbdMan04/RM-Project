package com.rms.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * One-time messages that survive a redirect (Post/Redirect/Get). Stored in the
 * session and removed by the layout after they are displayed.
 */
public final class Flash {

    public static final String KEY = "flash";

    public static class Message implements Serializable {
        private static final long serialVersionUID = 1L;
        private final String type;
        private final String text;

        public Message(String type, String text) {
            this.type = type;
            this.text = text;
        }

        /** Bootstrap alert type: success, danger, warning, info. */
        public String getType() {
            return type;
        }

        public String getText() {
            return text;
        }
    }

    private Flash() {
    }

    @SuppressWarnings("unchecked")
    private static void add(HttpServletRequest request, String type, String text) {
        HttpSession session = request.getSession();
        List<Message> messages = (List<Message>) session.getAttribute(KEY);
        if (messages == null) {
            messages = new ArrayList<>();
        }
        messages.add(new Message(type, text));
        session.setAttribute(KEY, messages);
    }

    public static void success(HttpServletRequest request, String text) {
        add(request, "success", text);
    }

    public static void error(HttpServletRequest request, String text) {
        add(request, "danger", text);
    }

    public static void warning(HttpServletRequest request, String text) {
        add(request, "warning", text);
    }

    public static void info(HttpServletRequest request, String text) {
        add(request, "info", text);
    }

    public static void errors(HttpServletRequest request, List<String> texts) {
        texts.forEach(t -> error(request, t));
    }
}
