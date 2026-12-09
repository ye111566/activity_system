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

    public User findByUserId(String userId) {
        String sql = "SELECT user_id, password, real_name, role, allow_pull, create_time "
                + "FROM users WHERE user_id = ?";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? read(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询用户失败", e);
        }
    }

    //管理员和注册都走这里 角色只能是student或者teacher
    public void insert(String userId, String password, String realName, String role) {
        String sql = "INSERT INTO users (user_id, password, real_name, role) VALUES (?, ?, ?, ?)";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, userId);
            ps.setString(2, password);
            ps.setString(3, realName);
            ps.setString(4, role);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("新增用户失败", e);
        }
    }

    public void update(String userId, String password, String realName) {
        String sql = "UPDATE users SET password = ?, real_name = ? WHERE user_id = ?";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, password);
            ps.setString(2, realName);
            ps.setString(3, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("修改用户失败", e);
        }
    }

    public void updateRealName(String userId, String realName) {
        String sql = "UPDATE users SET real_name = ? WHERE user_id = ?";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, realName);
            ps.setString(2, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("修改昵称失败", e);
        }
    }

    public void updatePassword(String userId, String password) {
        String sql = "UPDATE users SET password = ? WHERE user_id = ?";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, password);
            ps.setString(2, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("修改密码失败", e);
        }
    }

    public void updateAllowPull(String userId, boolean allowPull) {
        String sql = "UPDATE users SET allow_pull = ? WHERE user_id = ?";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, allowPull);
            ps.setString(2, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("修改设置失败", e);
        }
    }

    public void delete(String userId) {
        String sql = "DELETE FROM users WHERE user_id = ? AND role <> 'admin'";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("删除用户失败", e);
        }
    }

    //role传空字符串就是查所有老师和学生
    public List<User> list(String role) {
        String sql = "SELECT user_id, password, real_name, role, allow_pull, create_time "
                + "FROM users WHERE role <> 'admin' AND (? = '' OR role = ?) "
                + "ORDER BY role DESC, user_id";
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

    //老师编辑名单时用 查还没报名或者还在申请中的学生
    public List<User> listAddableStudents(int activityId) {
        String sql = "SELECT u.user_id, u.real_name, u.role FROM users u "
                + "WHERE u.role = 'student' AND u.allow_pull = 1 AND NOT EXISTS ("
                + "SELECT 1 FROM signups s WHERE s.activity_id = ? "
                + "AND s.user_id = u.user_id AND s.status IN ('signed', 'pending')) "
                + "ORDER BY u.user_id";
        List<User> list = new ArrayList<>();
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, activityId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    User user = new User();
                    user.userId = rs.getString("user_id");
                    user.realName = rs.getString("real_name");
                    user.role = rs.getString("role");
                    list.add(user);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询学生列表失败", e);
        }
    }

    private User read(ResultSet rs) throws SQLException {
        User user = new User();
        user.userId = rs.getString("user_id");
        user.password = rs.getString("password");
        user.realName = rs.getString("real_name");
        user.role = rs.getString("role");
        user.allowPull = rs.getBoolean("allow_pull");
        user.createTime = rs.getObject("create_time", LocalDateTime.class);
        return user;
    }
}
