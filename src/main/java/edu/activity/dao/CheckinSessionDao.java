package edu.activity.dao;

import edu.activity.model.CheckinSession;
import edu.activity.util.Db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class CheckinSessionDao {

    public int insert(int activityId, String code, int minutes, LocalDateTime endLimit,
                      String createBy) {
        String sql = "INSERT INTO checkin_sessions "
                + "(activity_id, code, start_time, end_time, create_by) "
                + "VALUES (?, ?, NOW(), LEAST(DATE_ADD(NOW(), INTERVAL ? MINUTE), ?), ?)";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, activityId);
            ps.setString(2, code);
            ps.setInt(3, minutes);
            ps.setObject(4, endLimit);
            ps.setString(5, createBy);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : -1;
            }
        } catch (SQLException e) {
            throw new RuntimeException("发布签到失败", e);
        }
    }

    public CheckinSession findById(int id) {
        String sql = "SELECT * FROM checkin_sessions WHERE session_id = ?";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? read(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询签到失败", e);
        }
    }

    public CheckinSession findActive(int activityId) {
        String sql = "SELECT * FROM checkin_sessions WHERE activity_id = ? "
                + "AND NOW() BETWEEN start_time AND end_time "
                + "ORDER BY session_id DESC LIMIT 1";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, activityId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? read(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询签到失败", e);
        }
    }

    public CheckinSession findLatest(int activityId) {
        String sql = "SELECT * FROM checkin_sessions WHERE activity_id = ? "
                + "ORDER BY session_id DESC LIMIT 1";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, activityId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? read(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询签到失败", e);
        }
    }

    //已经到点但还没处理过缺勤的签到
    public List<CheckinSession> findExpiredUnclosed() {
        String sql = "SELECT * FROM checkin_sessions WHERE closed = 0 AND end_time <= NOW()";
        List<CheckinSession> list = new ArrayList<>();
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(read(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询过期签到失败", e);
        }
    }

    //只让一个线程处理同一个签到
    public boolean closeIfUnclosed(int sessionId) {
        String sql = "UPDATE checkin_sessions SET closed = 1 WHERE session_id = ? AND closed = 0";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, sessionId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new RuntimeException("关闭签到失败", e);
        }
    }

    //5分钟内要结束 还没提醒过的签到
    public List<CheckinSession> findEndRemindable() {
        String sql = "SELECT * FROM checkin_sessions WHERE end_reminded = 0 AND closed = 0 "
                + "AND start_time <= NOW() AND end_time > NOW() "
                + "AND end_time <= DATE_ADD(NOW(), INTERVAL 5 MINUTE) "
                + "ORDER BY end_time";
        List<CheckinSession> list = new ArrayList<>();
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(read(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询签到结束提醒失败", e);
        }
    }

    //只让一个线程提醒同一个签到一次
    public boolean claimEndReminder(int sessionId) {
        String sql = "UPDATE checkin_sessions SET end_reminded = 1 "
                + "WHERE session_id = ? AND end_reminded = 0";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, sessionId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new RuntimeException("标记签到结束提醒失败", e);
        }
    }

    private CheckinSession read(ResultSet rs) throws SQLException {
        CheckinSession session = new CheckinSession();
        session.id = rs.getInt("session_id");
        session.activityId = rs.getInt("activity_id");
        session.code = rs.getString("code");
        session.startTime = rs.getObject("start_time", LocalDateTime.class);
        session.endTime = rs.getObject("end_time", LocalDateTime.class);
        session.createBy = rs.getString("create_by");
        session.createTime = rs.getObject("create_time", LocalDateTime.class);
        session.closed = rs.getBoolean("closed");
        session.endReminded = rs.getBoolean("end_reminded");
        return session;
    }
}
