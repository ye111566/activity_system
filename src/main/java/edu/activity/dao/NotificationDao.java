package edu.activity.dao;

import edu.activity.model.Notification;
import edu.activity.util.Db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class NotificationDao {

    public void insert(String userId, Integer activityId, String activityTitle, String type,
                       String category, String title, String content, boolean alert,
                       boolean openCheckin) {
        String sql = "INSERT INTO notifications "
                + "(user_id, activity_id, activity_title, type, category, title, content, "
                + "alert_flag, open_checkin) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, userId);
            ps.setObject(2, activityId);
            ps.setString(3, activityTitle);
            ps.setString(4, type);
            ps.setString(5, category);
            ps.setString(6, title);
            ps.setString(7, content);
            ps.setBoolean(8, alert);
            ps.setBoolean(9, openCheckin);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("新增消息失败", e);
        }
    }

    //老师后加的学生 如果活动开始提醒已经发过 就看这个学生有没有收到过
    public boolean hasStartReminder(String userId, int activityId) {
        String sql = "SELECT 1 FROM notifications WHERE user_id = ? AND activity_id = ? "
                + "AND type = 'reminder' AND category = 'prepare' LIMIT 1";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, userId);
            ps.setInt(2, activityId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询开始提醒失败", e);
        }
    }

    public List<Notification> listByUser(String userId) {        String sql = "SELECT * FROM notifications WHERE user_id = ? "
                + "ORDER BY created_time DESC, notification_id DESC";
        List<Notification> list = new ArrayList<>();
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(read(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询消息失败", e);
        }
    }

    //多个标签页同时轮询的时候 只有一个能把没弹过的alert领走 顺序按时间从早到晚
    public List<Notification> claimPending(String userId) {
        List<Notification> list = new ArrayList<>();
        try (Connection conn = Db.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String sql = "SELECT * FROM notifications WHERE user_id = ? "
                        + "AND alert_flag = 1 AND delivered_time IS NULL "
                        + "ORDER BY created_time, notification_id FOR UPDATE";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, userId);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            list.add(read(rs));
                        }
                    }
                }
                if (!list.isEmpty()) {
                    String update = "UPDATE notifications SET delivered_time = NOW() "
                            + "WHERE notification_id = ?";
                    try (PreparedStatement ps = conn.prepareStatement(update)) {
                        for (Notification n : list) {
                            ps.setInt(1, n.id);
                            ps.addBatch();
                        }
                        ps.executeBatch();
                    }
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("领取通知失败", e);
        }
        return list;
    }

    private Notification read(ResultSet rs) throws SQLException {
        Notification n = new Notification();
        n.id = rs.getInt("notification_id");
        n.userId = rs.getString("user_id");
        n.activityId = (Integer) rs.getObject("activity_id");
        n.activityTitle = rs.getString("activity_title");
        n.type = rs.getString("type");
        n.category = rs.getString("category");
        n.title = rs.getString("title");
        n.content = rs.getString("content");
        n.alert = rs.getBoolean("alert_flag");
        n.openCheckin = rs.getBoolean("open_checkin");
        n.createdTime = rs.getObject("created_time", LocalDateTime.class);
        n.deliveredTime = rs.getObject("delivered_time", LocalDateTime.class);
        return n;
    }
}
