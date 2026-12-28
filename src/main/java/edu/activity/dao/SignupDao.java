package edu.activity.dao;

import edu.activity.model.Signup;
import edu.activity.util.Db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class SignupDao {

    public Signup find(int activityId, String userId) {
        String sql = "SELECT * FROM signups WHERE activity_id = ? AND user_id = ?";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, activityId);
            ps.setString(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? read(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询报名记录失败", e);
        }
    }

    public void insert(int activityId, String userId, LocalDateTime signTime, String status) {
        String sql = "INSERT INTO signups (activity_id, user_id, sign_time, status) "
                + "VALUES (?, ?, ?, ?)";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, activityId);
            ps.setString(2, userId);
            ps.setObject(3, signTime);
            ps.setString(4, status);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("报名失败", e);
        }
    }

    //之前取消过就重新改回去 签到状态也清掉
    public void reSignup(int id, LocalDateTime signTime, String status) {
        String sql = "UPDATE signups SET status = ?, sign_time = ?, "
                + "checkin_status = NULL, checkin_time = NULL, checkin_type = NULL "
                + "WHERE signup_id = ?";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setObject(2, signTime);
            ps.setInt(3, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("报名失败", e);
        }
    }

    public void updateStatus(int id, String status) {
        String sql = "UPDATE signups SET status = ? WHERE signup_id = ?";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("修改报名状态失败", e);
        }
    }

    public void delete(int activityId, String userId) {
        String sql = "DELETE FROM signups WHERE activity_id = ? AND user_id = ?";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, activityId);
            ps.setString(2, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("删除报名记录失败", e);
        }
    }

    public void cancel(int id) {
        String sql = "UPDATE signups SET status = 'cancelled', checkin_status = NULL, "
                + "checkin_time = NULL, checkin_type = NULL WHERE signup_id = ?";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("取消报名失败", e);
        }
    }

    public int countSigned(int activityId) {
        String sql = "SELECT COUNT(*) FROM signups WHERE activity_id = ? AND status = 'signed'";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, activityId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new RuntimeException("统计报名人数失败", e);
        }
    }

    //活动开始前提醒所有已经报名的学生
    public List<String> listSignedUserIds(int activityId) {
        String sql = "SELECT user_id FROM signups WHERE activity_id = ? AND status = 'signed'";
        List<String> list = new ArrayList<>();
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, activityId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(rs.getString("user_id"));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询报名学生失败", e);
        }
    }

    //发布签到时给已报名而且还没签到的学生发消息
    public List<String> listCheckinUsers(int activityId) {
        String sql = "SELECT user_id FROM signups WHERE activity_id = ? AND status = 'signed' "
                + "AND (checkin_status IS NULL OR checkin_status = 'absent')";
        List<String> list = new ArrayList<>();
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, activityId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(rs.getString("user_id"));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询签到学生失败", e);
        }
    }

    //present或者absent time传null就是absent
    public void setCheckin(int id, String status, LocalDateTime time, String type) {
        String sql = "UPDATE signups SET checkin_status = ?, checkin_time = ?, "
                + "checkin_type = ? WHERE signup_id = ?";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setObject(2, time);
            ps.setString(3, type);
            ps.setInt(4, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("修改签到状态失败", e);
        }
    }

    public List<Signup> listByUser(String userId) {
        String sql = "SELECT s.*, a.title AS activity_title, a.category, a.location, "
                + "a.start_time, a.end_time, "
                + "(SELECT cs.session_id FROM checkin_sessions cs "
                + "WHERE cs.activity_id = a.activity_id "
                + "AND NOW() BETWEEN cs.start_time AND cs.end_time "
                + "ORDER BY cs.session_id DESC LIMIT 1) AS active_session_id, "
                + "(SELECT cs.end_time FROM checkin_sessions cs "
                + "WHERE cs.activity_id = a.activity_id "
                + "AND NOW() BETWEEN cs.start_time AND cs.end_time "
                + "ORDER BY cs.session_id DESC LIMIT 1) AS active_session_end "
                + "FROM signups s JOIN activities a ON a.activity_id = s.activity_id "
                + "WHERE s.user_id = ? ORDER BY a.start_time DESC";
        List<Signup> list = new ArrayList<>();
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Signup s = read(rs);
                    s.activityTitle = rs.getString("activity_title");
                    s.category = rs.getString("category");
                    s.location = rs.getString("location");
                    s.startTime = rs.getObject("start_time", LocalDateTime.class);
                    s.endTime = rs.getObject("end_time", LocalDateTime.class);
                    s.activeSessionId = rs.getObject("active_session_id") == null
                            ? null : ((Number) rs.getObject("active_session_id")).intValue();
                    s.activeSessionEnd = rs.getObject("active_session_end", LocalDateTime.class);
                    list.add(s);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询报名记录失败", e);
        }
    }

    public List<Signup> listByActivity(int activityId) {
        String sql = "SELECT s.*, u.real_name, a.title AS activity_title, a.category, "
                + "a.location, a.start_time, a.end_time "
                + "FROM signups s "
                + "JOIN users u ON u.user_id = s.user_id "
                + "JOIN activities a ON a.activity_id = s.activity_id "
                + "WHERE s.activity_id = ? ORDER BY s.sign_time";
        List<Signup> list = new ArrayList<>();
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, activityId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Signup s = read(rs);
                    s.realName = rs.getString("real_name");
                    s.activityTitle = rs.getString("activity_title");
                    s.category = rs.getString("category");
                    s.location = rs.getString("location");
                    s.startTime = rs.getObject("start_time", LocalDateTime.class);
                    s.endTime = rs.getObject("end_time", LocalDateTime.class);
                    list.add(s);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询报名名单失败", e);
        }
    }

    //学生活动详情看参与人
    public List<String> listParticipantNames(int activityId) {
        String sql = "SELECT u.real_name FROM signups s "
                + "JOIN users u ON u.user_id = s.user_id "
                + "WHERE s.activity_id = ? AND s.status = 'signed' ORDER BY s.sign_time";
        List<String> list = new ArrayList<>();
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, activityId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(rs.getString("real_name"));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询参与人失败", e);
        }
    }

    public List<Signup> listUnchecked(int activityId) {
        String sql = "SELECT * FROM signups WHERE activity_id = ? AND status = 'signed' "
                + "AND checkin_status IS NULL";
        List<Signup> list = new ArrayList<>();
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, activityId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(read(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("查询未签到学生失败", e);
        }
    }

    public int countPresent(int activityId) {
        String sql = "SELECT COUNT(*) FROM signups WHERE activity_id = ? "
                + "AND status = 'signed' AND checkin_status = 'present'";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, activityId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new RuntimeException("统计签到人数失败", e);
        }
    }

    private Signup read(ResultSet rs) throws SQLException {
        Signup s = new Signup();
        s.id = rs.getInt("signup_id");
        s.activityId = rs.getInt("activity_id");
        s.userId = rs.getString("user_id");
        s.signTime = rs.getObject("sign_time", LocalDateTime.class);
        s.status = rs.getString("status");
        s.checkinStatus = rs.getString("checkin_status");
        s.checkinTime = rs.getObject("checkin_time", LocalDateTime.class);
        s.checkinType = rs.getString("checkin_type");
        return s;
    }
}
