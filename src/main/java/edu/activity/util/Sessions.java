package edu.activity.util;

import edu.activity.model.User;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

public final class Sessions {

    public static final String LOGIN_USER = "loginUser";

    private Sessions() {
    }

    public static User current(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        return (User) session.getAttribute(LOGIN_USER);
    }

    public static boolean isAdmin(HttpServletRequest request) {
        User user = current(request);
        return user != null && user.isAdmin();
    }
}
