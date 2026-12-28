package edu.activity.service;

import edu.activity.dao.NotificationDao;
import edu.activity.model.Activity;
import edu.activity.model.CheckinSession;
import edu.activity.model.Notification;
import edu.activity.model.Signup;
import edu.activity.model.User;

import java.time.format.DateTimeFormatter;
import java.util.List;

//所有消息和弹窗都从这个类发 在线弹窗和离线弹窗共用 notifications 表
//alert_flag 决定要不要弹 delivered_time 为空就是离线还没弹 下次轮询领
public class MessageService {

    private final NotificationDao notificationDao = new NotificationDao();

    public void applySubmitted(Activity activity, User student) {
        send(student.userId, "applied", "prepare", "申请已提交",
                "你申请加入活动「" + activity.title + "」，等待老师审核",
                activity, false, false);
        send(activity.createBy, "applied", "prepare", "新的加入申请",
                nameOf(student) + "申请加入活动「" + activity.title + "」，请审核",
                activity, true, false);
    }

    public void joined(Activity activity, User student, boolean byTeacher) {
        send(student.userId, "joined", "prepare", "加入活动",
                byTeacher ? "老师把你加入了活动「" + activity.title + "」"
                        : "你加入了活动「" + activity.title + "」",
                activity, false, false);
        send(activity.createBy, "joined", "prepare", "有人加入活动",
                byTeacher ? "你把" + nameOf(student) + "加入了活动「" + activity.title + "」"
                        : nameOf(student) + "加入了活动「" + activity.title + "」",
                activity, false, false);
    }

    public void exited(Activity activity, User student, boolean pending) {
        String action = pending ? "撤回了加入活动「" + activity.title + "」的申请"
                : "退出了活动「" + activity.title + "」";
        send(student.userId, "exited", "prepare", pending ? "撤回申请" : "退出活动",
                "你" + action, activity, false, false);
        send(activity.createBy, "exited", "prepare", pending ? "有人撤回申请" : "有人退出活动",
                nameOf(student) + action, activity, false, false);
    }

    public void approved(Activity activity, User student) {
        send(student.userId, "approved", "prepare", "申请通过",
                "老师通过了你在「" + activity.title + "」的申请，你已经加入活动",
                activity, true, false);
        send(activity.createBy, "approved", "prepare", "你通过了申请",
                "你通过了" + nameOf(student) + "加入活动「" + activity.title + "」的申请",
                activity, false, false);
    }

    public void rejected(Activity activity, User student) {
        send(student.userId, "rejected", "prepare", "申请被拒绝",
                "老师拒绝了你加入活动「" + activity.title + "」的申请",
                activity, true, false);
        send(activity.createBy, "rejected", "prepare", "你拒绝了申请",
                "你拒绝了" + nameOf(student) + "加入活动「" + activity.title + "」的申请",
                activity, false, false);
    }

    public void removedByTeacher(Activity activity, User student) {
        send(student.userId, "removed", "prepare", "移出活动",
                "老师把你移出了活动「" + activity.title + "」",
                activity, true, false);
        send(activity.createBy, "removed", "prepare", "你移出了学生",
                "你把" + nameOf(student) + "移出了活动「" + activity.title + "」",
                activity, false, false);
    }

    public void sessionStarted(Activity activity, CheckinSession session, List<String> userIds) {
        String endText = session.endTime.format(DateTimeFormatter.ofPattern("MM-dd HH:mm"));
        String content = "活动「" + activity.title + "」开始签到了，口令 " + session.code
                + "，请在 " + endText + " 前签到";
        for (String userId : userIds) {
            send(userId, "session", "checkin", "签到开始", content, activity, true, true);
        }
    }

    public void activityStartReminder(Activity activity, List<String> userIds) {
        String startText = activity.startTime.format(DateTimeFormatter.ofPattern("MM-dd HH:mm"));
        String content = "活动「" + activity.title + "」将在 " + startText + " 开始，地点 "
                + activity.location + "，记得按时参加";
        for (String userId : userIds) {
            send(userId, "reminder", "prepare", "活动即将开始", content,
                    activity, true, false);
        }
    }

    public void checkinEndReminder(Activity activity, CheckinSession session, List<String> userIds) {
        String endText = session.endTime.format(DateTimeFormatter.ofPattern("MM-dd HH:mm"));
        String content = "活动「" + activity.title + "」的签到将在 " + endText
                + " 结束，你还没有签到，请尽快签到，口令 " + session.code;
        for (String userId : userIds) {
            send(userId, "reminder", "checkin", "签到即将截止", content,
                    activity, true, true);
        }
    }

    public void checkedIn(Activity activity, User student, int present) {
        send(student.userId, "checked", "checkin", "签到成功",
                "你在活动「" + activity.title + "」签到成功", activity, false, false);
        send(activity.createBy, "checked", "checkin", "学生完成签到",
                nameOf(student) + "在活动「" + activity.title + "」签到成功，当前已签到"
                        + present + "/" + activity.capacity + "人",
                activity, false, false);
    }

    public void attendanceChanged(Activity activity, String studentId, boolean present) {
        String status = present ? "签到" : "缺勤";
        send(studentId, "attendance", "checkin", "签到状态修改",
                "老师把你的活动「" + activity.title + "」签到状态改成了" + status
                        + (present ? "" : "，请重新签到"),
                activity, true, !present);
    }

    public void autoAbsent(Activity activity, Signup signup) {
        send(signup.userId, "attendance", "checkin", "签到缺勤",
                "活动「" + activity.title + "」的签到已经结束，你没有签到，被记为缺勤",
                activity, true, false);
    }

    public void sessionEnded(Activity activity, int present, int absent) {
        send(activity.createBy, "attendance", "checkin", "签到结束",
                "活动「" + activity.title + "」的签到结束，已签到" + present
                        + "人，缺勤" + absent + "人",
                activity, false, false);
    }

    public List<Notification> list(String userId) {
        return notificationDao.listByUser(userId);
    }

    public List<Notification> claimPending(String userId) {
        return notificationDao.claimPending(userId);
    }

    private void send(String userId, String type, String category, String title, String content,
                      Activity activity, boolean alert, boolean openCheckin) {
        notificationDao.insert(userId, activity.id, activity.title, type, category, title,
                content, alert, openCheckin);
    }

    private String nameOf(User user) {
        return user.realName + "（" + user.userId + "）";
    }
}
