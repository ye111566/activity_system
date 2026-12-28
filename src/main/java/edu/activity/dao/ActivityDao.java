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

    private static final String SELECT = "SELECT a.*, u.real_name AS teacher_name, "
            + "(SELECT COUNT(*) FROM signups s WHERE s.activity_id = a.activity_id "
            + "AND s.status = 'signed') AS signup_count, "
            + "(SELECT COUNT(*) FROM signups s WHERE s.activity_id = a.activity_id "
            + "AND s.status = 'signed' AND s.checkin_status = 'present') AS present_count "
            + "FROM activities a LEFT JOIN users u ON u.user_id = a.create_by";

    public List<Activity> findAll(String keyword) {
        String sql = SELECT + " WHERE a.title LIKE ? ORDER BY a.start_time DESC";
        List<Activity> list = new ArrayList<>();
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "%" + keyword + "%");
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

    public List<Activity> findByTeacher(String teacherId) {
        String sql = SELECT + " WHERE a.create_by = ? ORDER BY a.start_time DESC";
        List<Activity> list = new ArrayList<>();
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, teacherId);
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

    //30分钟内要开始 还没提醒过的活动
    public List<Activity> findStartRemindable() {
        String sql = SELECT + " WHERE a.start_reminded = 0 "
                + "AND a.start_time > NOW() "
                + "AND a.start_time <= DATE_ADD(NOW(), INTERVAL 30 MINUTE) "
                + "ORDER BY a.start_time";
        List<Activity> list = new ArrayList<>();
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(read(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询活动开始提醒失败", e);
        }
    }

    //只让一个线程提醒同一个活动一次
    public boolean claimStartReminder(int activityId) {
        String sql = "UPDATE activities SET start_reminded = 1 "
                + "WHERE activity_id = ? AND start_reminded = 0";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, activityId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new RuntimeException("标记活动开始提醒失败", e);
        }
    }

    public int insert(Activity a) {
        String sql = "INSERT INTO activities "
                + "(title, category, location, start_time, end_time, capacity, need_apply, "
                + "description, create_by, create_time) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, a.title);
            ps.setString(2, a.category);
            ps.setString(3, a.location);
            ps.setObject(4, a.startTime);
            ps.setObject(5, a.endTime);
            ps.setInt(6, a.capacity);
            ps.setBoolean(7, a.needApply);
            ps.setString(8, a.description);
            ps.setString(9, a.createBy);
            ps.setObject(10, a.createTime);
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
                + "start_reminded = CASE WHEN start_time = ? THEN start_reminded ELSE 0 END, "
                + "start_time = ?, end_time = ?, capacity = ?, need_apply = ?, "
                + "description = ? WHERE activity_id = ?";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, a.title);
            ps.setString(2, a.category);
            ps.setString(3, a.location);
            ps.setObject(4, a.startTime);
            ps.setObject(5, a.startTime);
            ps.setObject(6, a.endTime);
            ps.setInt(7, a.capacity);
            ps.setBoolean(8, a.needApply);
            ps.setString(9, a.description);
            ps.setInt(10, a.id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("修改活动失败", e);
        }
    }

    public void delete(int id) {
        String sql = "DELETE FROM activities WHERE activity_id = ?";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("删除活动失败", e);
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
        a.capacity = rs.getInt("capacity");
        a.needApply = rs.getBoolean("need_apply");
        a.startReminded = rs.getBoolean("start_reminded");
        a.description = rs.getString("description");
        a.createBy = rs.getString("create_by");
        a.createTime = rs.getObject("create_time", LocalDateTime.class);
        a.teacherName = rs.getString("teacher_name");
        a.signupCount = rs.getInt("signup_count");
        a.presentCount = rs.getInt("present_count");
        return a;
    }
}
