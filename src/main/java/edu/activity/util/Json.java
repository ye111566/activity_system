package edu.activity.util;

import edu.activity.model.Activity;
import edu.activity.model.CheckinSession;
import edu.activity.model.Notification;
import edu.activity.model.Signup;
import edu.activity.model.User;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class Json {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter TIME_SEC = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private Json() {
    }

    public static void write(HttpServletResponse response, int status, String body) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");
        response.setHeader("Cache-Control", "no-store");
        response.getWriter().write(body);
    }

    public static String ok(String message) {
        return ok(message, "null");
    }

    public static String ok(String message, String data) {
        return "{\"code\":\"SUCCESS\",\"message\":\"" + escape(message) + "\",\"data\":" + data + "}";
    }

    public static String fail(String code, String message) {
        return "{\"code\":\"" + escape(code) + "\",\"message\":\"" + escape(message)
                + "\",\"data\":null}";
    }

    public static String user(User user) {
        return "{\"userId\":" + str(user.userId)
                + ",\"realName\":" + str(user.realName)
                + ",\"role\":" + str(user.role)
                + ",\"allowPull\":" + user.allowPull
                + ",\"createTime\":" + str(time(user.createTime)) + "}";
    }

    public static String users(List<User> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(user(list.get(i)));
        }
        return sb.append(']').toString();
    }

    public static String activity(Activity a, boolean withCode) {
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"id\":").append(a.id);
        sb.append(",\"title\":").append(str(a.title));
        sb.append(",\"category\":").append(str(a.category));
        sb.append(",\"location\":").append(str(a.location));
        sb.append(",\"startTime\":").append(str(time(a.startTime)));
        sb.append(",\"endTime\":").append(str(time(a.endTime)));
        sb.append(",\"capacity\":").append(a.capacity);
        sb.append(",\"needApply\":").append(a.needApply);
        sb.append(",\"signupCount\":").append(a.signupCount);
        sb.append(",\"presentCount\":").append(a.presentCount);
        sb.append(",\"remaining\":").append(a.remaining());
        sb.append(",\"description\":").append(str(a.description));
        sb.append(",\"createBy\":").append(str(a.createBy));
        sb.append(",\"teacherName\":").append(str(a.teacherName));
        sb.append(",\"phase\":").append(str(a.phase));
        sb.append(",\"signupOpen\":").append(a.signupOpen);
        sb.append(",\"checkinOpen\":").append(a.checkinOpen);
        sb.append(",\"ended\":").append(a.ended);
        sb.append(",\"myStatus\":").append(str(a.myStatus));
        sb.append(",\"myCheckinStatus\":").append(str(a.myCheckinStatus));
        sb.append(",\"myCheckinTime\":").append(str(time(a.myCheckinTime)));
        sb.append(",\"activeSessionId\":").append(a.activeSessionId == null ? "null" : a.activeSessionId);
        sb.append(",\"activeSessionEnd\":").append(str(time(a.activeSessionEnd)));
        sb.append(",\"latestSessionId\":").append(a.latestSessionId == null ? "null" : a.latestSessionId);
        sb.append(",\"latestSessionStart\":").append(str(time(a.latestSessionStart)));
        sb.append(",\"latestSessionEnd\":").append(str(time(a.latestSessionEnd)));
        sb.append(",\"latestSessionActive\":").append(a.latestSessionActive);
        sb.append(",\"participants\":").append(stringList(a.participants));
        if (withCode) {
            sb.append(",\"signCode\":").append(str(a.latestSessionCode));
        }
        return sb.append('}').toString();
    }

    public static String activities(List<Activity> list, boolean withCode) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(activity(list.get(i), withCode));
        }
        return sb.append(']').toString();
    }

    public static String signups(List<Signup> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            Signup s = list.get(i);
            sb.append('{')
                    .append("\"id\":").append(s.id)
                    .append(",\"activityId\":").append(s.activityId)
                    .append(",\"activityTitle\":").append(str(s.activityTitle))
                    .append(",\"category\":").append(str(s.category))
                    .append(",\"location\":").append(str(s.location))
                    .append(",\"startTime\":").append(str(time(s.startTime)))
                    .append(",\"endTime\":").append(str(time(s.endTime)))
                    .append(",\"userId\":").append(str(s.userId))
                    .append(",\"realName\":").append(str(s.realName))
                    .append(",\"signTime\":").append(str(time(s.signTime)))
                    .append(",\"status\":").append(str(s.status))
                    .append(",\"checkinStatus\":").append(str(s.checkinStatus))
                    .append(",\"checkinTime\":").append(str(time(s.checkinTime)))
                    .append(",\"checkinType\":").append(str(s.checkinType))
                    .append(",\"activeSessionId\":")
                    .append(s.activeSessionId == null ? "null" : s.activeSessionId)
                    .append(",\"activeSessionEnd\":").append(str(time(s.activeSessionEnd)))
                    .append('}');
        }
        return sb.append(']').toString();
    }

    //老师发布签到以后返回口令
    public static String session(CheckinSession s) {
        return "{\"sessionId\":" + s.id
                + ",\"activityId\":" + s.activityId
                + ",\"activityTitle\":" + str(s.activityTitle)
                + ",\"code\":" + str(s.code)
                + ",\"startTime\":" + str(time(s.startTime))
                + ",\"endTime\":" + str(time(s.endTime)) + "}";
    }

    //学生消息中心
    public static String notifications(List<Notification> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            Notification n = list.get(i);
            sb.append('{')
                    .append("\"id\":").append(n.id)
                    .append(",\"activityId\":").append(n.activityId == null ? "null" : n.activityId)
                    .append(",\"activityTitle\":").append(str(n.activityTitle))
                    .append(",\"type\":").append(str(n.type))
                    .append(",\"category\":").append(str(n.category))
                    .append(",\"title\":").append(str(n.title))
                    .append(",\"content\":").append(str(n.content))
                    .append(",\"alert\":").append(n.alert)
                    .append(",\"openCheckin\":").append(n.openCheckin)
                    .append(",\"createdTime\":").append(str(timeSecond(n.createdTime)))
                    .append(",\"delivered\":").append(n.deliveredTime != null)
                    .append('}');
        }
        return sb.append(']').toString();
    }

    private static String time(LocalDateTime value) {
        return value == null ? null : TIME.format(value);
    }

    private static String stringList(List<String> list) {
        if (list == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(str(list.get(i)));
        }
        return sb.append(']').toString();
    }

    private static String timeSecond(LocalDateTime value) {
        return value == null ? null : TIME_SEC.format(value);
    }

    private static String str(String value) {
        return value == null ? "null" : "\"" + escape(value) + "\"";
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(value.length() + 16);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }
}
