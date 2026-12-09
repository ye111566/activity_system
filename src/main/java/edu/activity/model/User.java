package edu.activity.model;

import java.time.LocalDateTime;

public class User {

    public String userId;
    public String password;
    public String realName;
    public String role;
    public boolean allowPull;
    public LocalDateTime createTime;

    public boolean isAdmin() {
        return "admin".equals(role);
    }

    public boolean isTeacher() {
        return "teacher".equals(role);
    }

    public boolean isStudent() {
        return "student".equals(role);
    }
}
