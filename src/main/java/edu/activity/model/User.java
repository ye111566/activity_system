package edu.activity.model;

import java.time.LocalDateTime;

public class User {

    public String username;
    public String password;
    public String realName;
    public String role;
    public String phone;
    public LocalDateTime createTime;

    public boolean isAdmin() {
        return "admin".equals(role);
    }
}
