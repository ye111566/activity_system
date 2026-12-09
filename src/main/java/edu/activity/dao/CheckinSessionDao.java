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

    //学生通知用 只查自己报名了而且还没签到的活动
    public List<CheckinSession> findActiveByUser(String userId) {
        String sql = "SELECT cs.*, a.title AS activity_title "
                + "FROM checkin_sessions cs "
                + "JOIN activities a ON a.activity_id = cs.activity_id "
                + "JOIN signups s ON s.activity_id = cs.activity_id AND s.user_id = ? "
                + "WHERE s.status = 'signed' "
                + "AND (s.checkin_status IS NULL OR s.checkin_status = 'absent') "
                + "AND NOW() BETWEEN cs.start_time AND cs.end_time "
                + "AND NOW() BETWEEN a.start_time AND a.end_time "
                + "ORDER BY cs.session_id DESC";
        List<CheckinSession> list = new ArrayList<>();
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    CheckinSession session = read(rs);
                    session.activityTitle = rs.getString("activity_title");
                    list.add(session);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询签到通知失败", e);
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
        return session;
    }
}
