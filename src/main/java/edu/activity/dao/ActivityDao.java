package edu.activity.dao;

import edu.activity.model.Activity;
import edu.activity.util.Db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ActivityDao {

    private static final String SELECT = "SELECT a.*, "
            + "(SELECT COUNT(*) FROM signups s "
            + "WHERE s.activity_id = a.activity_id AND s.status = 'signed') AS signup_count "
            + "FROM activities a";

    public List<Activity> findAll(String keyword, String status) {
        StringBuilder sql = new StringBuilder(SELECT);
        sql.append(" WHERE a.title LIKE ?");
        if (!status.isEmpty()) {
            sql.append(" AND a.status = ?");
        }
        sql.append(" ORDER BY a.start_time DESC");

        List<Activity> list = new ArrayList<>();
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            ps.setString(1, "%" + keyword + "%");
            if (!status.isEmpty()) {
                ps.setString(2, status);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(read(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询活动失败", e);
        }
    }

    public Activity findById(int id) {
        String sql = SELECT + " WHERE a.activity_id = ?";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? read(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询活动失败", e);
        }
    }

    public int insert(Activity a) {
        String sql = "INSERT INTO activities "
                + "(title, category, location, start_time, end_time, sign_start, sign_end, "
                + "capacity, sign_code, description, status, create_by, create_time) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, a.title);
            ps.setString(2, a.category);
            ps.setString(3, a.location);
            ps.setObject(4, a.startTime);
            ps.setObject(5, a.endTime);
            ps.setObject(6, a.signStart);
            ps.setObject(7, a.signEnd);
            ps.setInt(8, a.capacity);
            ps.setString(9, a.signCode);
            ps.setString(10, a.description);
            ps.setString(11, a.status);
            ps.setString(12, a.createBy);
            ps.setObject(13, a.createTime);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : -1;
            }
        } catch (SQLException e) {
            throw new RuntimeException("新增活动失败", e);
        }
    }

    public void update(Activity a) {
        String sql = "UPDATE activities SET title = ?, category = ?, location = ?, "
                + "start_time = ?, end_time = ?, sign_start = ?, sign_end = ?, "
                + "capacity = ?, sign_code = ?, description = ? WHERE activity_id = ?";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, a.title);
            ps.setString(2, a.category);
            ps.setString(3, a.location);
            ps.setObject(4, a.startTime);
            ps.setObject(5, a.endTime);
            ps.setObject(6, a.signStart);
            ps.setObject(7, a.signEnd);
            ps.setInt(8, a.capacity);
            ps.setString(9, a.signCode);
            ps.setString(10, a.description);
            ps.setInt(11, a.id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("修改活动失败", e);
        }
    }

    public void cancel(int id) {
        String sql = "UPDATE activities SET status = 'cancelled' WHERE activity_id = ?";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("取消活动失败", e);
        }
    }

    private Activity read(ResultSet rs) throws SQLException {
        Activity a = new Activity();
        a.id = rs.getInt("activity_id");
        a.title = rs.getString("title");
        a.category = rs.getString("category");
        a.location = rs.getString("location");
        a.startTime = rs.getObject("start_time", LocalDateTime.class);
        a.endTime = rs.getObject("end_time", LocalDateTime.class);
        a.signStart = rs.getObject("sign_start", LocalDateTime.class);
        a.signEnd = rs.getObject("sign_end", LocalDateTime.class);
        a.capacity = rs.getInt("capacity");
        a.signCode = rs.getString("sign_code");
        a.description = rs.getString("description");
        a.status = rs.getString("status");
        a.createBy = rs.getString("create_by");
        a.createTime = rs.getObject("create_time", LocalDateTime.class);
        a.signupCount = rs.getInt("signup_count");
        return a;
    }
}
