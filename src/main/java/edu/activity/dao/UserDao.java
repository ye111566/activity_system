package edu.activity.dao;

import edu.activity.model.User;
import edu.activity.util.Db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class UserDao {

    public User findByUsername(String username) {
        String sql = "SELECT username, password, real_name, role, create_time "
                + "FROM users WHERE username = ?";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? read(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询用户失败", e);
        }
    }

    //管理员和注册都走这里 角色只能是student或者teacher
    public void insert(String username, String password, String realName, String role) {
        String sql = "INSERT INTO users (username, password, real_name, role) VALUES (?, ?, ?, ?)";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, password);
            ps.setString(3, realName);
            ps.setString(4, role);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("新增用户失败", e);
        }
    }

    public void update(String username, String password, String realName) {
        String sql = "UPDATE users SET password = ?, real_name = ? WHERE username = ?";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, password);
            ps.setString(2, realName);
            ps.setString(3, username);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("修改用户失败", e);
        }
    }

    public void delete(String username) {
        String sql = "DELETE FROM users WHERE username = ? AND role <> 'admin'";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("删除用户失败", e);
        }
    }

    //role传空字符串就是查所有老师和学生
    public List<User> list(String role) {
        String sql = "SELECT username, password, real_name, role, create_time FROM users "
                + "WHERE role <> 'admin' AND (? = '' OR role = ?) ORDER BY role DESC, username";
        List<User> list = new ArrayList<>();
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, role);
            ps.setString(2, role);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(read(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询用户列表失败", e);
        }
    }

    private User read(ResultSet rs) throws SQLException {
        User user = new User();
        user.username = rs.getString("username");
        user.password = rs.getString("password");
        user.realName = rs.getString("real_name");
        user.role = rs.getString("role");
        user.createTime = rs.getObject("create_time", LocalDateTime.class);
        return user;
    }
}
