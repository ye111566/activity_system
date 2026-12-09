package edu.activity.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class Db {

    private static final String URL = System.getenv("ACTIVITY_DB_URL");
    private static final String USER = System.getenv("ACTIVITY_DB_USER");
    private static final String PASSWORD = System.getenv("ACTIVITY_DB_PASSWORD");

    private Db() {
    }

    public static Connection getConnection() throws SQLException {
        if (URL == null || URL.isEmpty()) {
            throw new SQLException("没有配置 ACTIVITY_DB_URL 环境变量");
        }
        try {
            //tomcat下要用Class.forName注册驱动,不然DriverManager找不到
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("没有找到mysql驱动", e);
        }
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
