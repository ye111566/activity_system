package edu.activity.dao;

import edu.activity.model.User;
import edu.activity.util.Db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;

public class UserDao {

    public User findByUsername(String username) {
        String sql = "SELECT username, password, real_name, role, phone, create_time "
                + "FROM users WHERE username = ?";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                User user = new User();
                user.username = rs.getString("username");
                user.password = rs.getString("password");
                user.realName = rs.getString("real_name");
                user.role = rs.getString("role");
                user.phone = rs.getString("phone");
                user.createTime = rs.getObject("create_time", LocalDateTime.class);
                return user;
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询用户失败", e);
        }
    }
}
