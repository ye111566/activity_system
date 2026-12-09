package edu.activity.util;

import javax.servlet.http.HttpServletRequest;

public final class Params {

    private Params() {
    }

    public static String get(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        return value == null ? "" : value.trim();
    }

    public static int getInt(HttpServletRequest request, String name) {
        String value = get(request, name);
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
