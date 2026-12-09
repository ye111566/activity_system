package edu.activity.service;

import edu.activity.dao.ActivityDao;
import edu.activity.dao.CheckinSessionDao;
import edu.activity.dao.SignupDao;
import edu.activity.model.Activity;
import edu.activity.model.CheckinSession;
import edu.activity.model.Signup;
import edu.activity.model.User;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Random;

public class CheckinService {

    private final ActivityDao activityDao = new ActivityDao();
    private final SignupDao signupDao = new SignupDao();
    private final CheckinSessionDao sessionDao = new CheckinSessionDao();
    private final NotificationService notificationService = new NotificationService();
    private final Random random = new Random();

    //老师发布签到 只能活动进行中发布
    public CheckinSession publish(User teacher, int activityId, String mode, String code,
                                  int minutes) {
        Activity a = requireOwn(teacher, activityId);
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(a.startTime)) {
            throw new ServiceException("CHECKIN_CLOSED", "活动还没开始,不能发布签到");
        }
        if (!now.isBefore(a.endTime)) {
            throw new ServiceException("CHECKIN_CLOSED", "活动已经结束,不能发布签到");
        }
        if (sessionDao.findActive(activityId) != null) {
            throw new ServiceException("SESSION_OPEN", "这个活动已经有签到在进行中");
        }
        if (minutes < 1 || minutes > 180) {
            throw new ServiceException("INVALID_PARAMETER", "签到持续时间要在1到180分钟之间");
        }

        String finalCode;
        if ("fixed".equals(mode)) {
            if (!code.matches("\\d{4}")) {
                throw new ServiceException("INVALID_PARAMETER", "固定口令必须是4位数字");
            }
            finalCode = code;
        } else {
            finalCode = String.valueOf(1000 + random.nextInt(9000));
        }

        //签到最晚到活动结束
        int id = sessionDao.insert(activityId, finalCode, minutes, a.endTime, teacher.userId);
        CheckinSession session = sessionDao.findById(id);
        if (session == null) {
            throw new ServiceException("INTERNAL_ERROR", "发布签到失败");
        }
        session.activityTitle = a.title;

        String endText = session.endTime.format(DateTimeFormatter.ofPattern("MM-dd HH:mm"));
        String content = "活动「" + a.title + "」开始签到了，口令 " + finalCode
                + "，请在 " + endText + " 前签到";
        for (String userId : signupDao.listCheckinUsers(activityId)) {
            notificationService.notify(userId, "session", "checkin", "签到开始", content,
                    a, true, true);
        }
        return session;
    }

    public void studentCheckin(User student, int activityId, String code) {
        Activity a = activityDao.findById(activityId);
        if (a == null) {
            throw new ServiceException("NOT_FOUND", "活动不存在");
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(a.startTime) || !now.isBefore(a.endTime)) {
            throw new ServiceException("CHECKIN_CLOSED", "当前不在活动进行时间");
        }
        CheckinSession session = sessionDao.findActive(activityId);
        if (session == null) {
            throw new ServiceException("CHECKIN_CLOSED", "当前没有开放的签到");
        }
        if (!session.code.equals(code)) {
            throw new ServiceException("BAD_CODE", "签到口令不正确");
        }
        Signup signup = signupDao.find(activityId, student.userId);
        if (signup == null || !"signed".equals(signup.status)) {
            throw new ServiceException("NOT_SIGNED", "你还没有报名这个活动");
        }
        if ("present".equals(signup.checkinStatus)) {
            throw new ServiceException("ALREADY_CHECKED", "你已经签到过了");
        }
        signupDao.setCheckin(signup.id, "present", LocalDateTime.now(), "code");
        notificationService.notify(student.userId, "checked", "checkin", "签到成功",
                "你在活动「" + a.title + "」签到成功", a, false, false);
        int present = signupDao.countPresent(activityId);
        notificationService.notify(a.createBy, "checked", "checkin", "学生完成签到",
                student.realName + "（" + student.userId + "）在活动「" + a.title
                        + "」签到成功，当前已签到" + present + "/" + a.capacity + "人",
                a, false, false);
    }

    public List<Signup> attendees(User teacher, int activityId) {
        requireOwn(teacher, activityId);
        return signupDao.listByActivity(activityId);
    }

    public List<Signup> adminAttendees(int activityId) {
        if (activityDao.findById(activityId) == null) {
            throw new ServiceException("NOT_FOUND", "活动不存在");
        }
        return signupDao.listByActivity(activityId);
    }

    //老师改签到状态 活动进行和结束都能改
    public void teacherSetStatus(User teacher, int activityId, String userId, String status) {
        Activity a = requireOwn(teacher, activityId);
        if ("signup".equals(phaseOf(a, LocalDateTime.now()))) {
            throw new ServiceException("FORBIDDEN", "活动还没开始,不能修改签到状态");
        }
        if (!"present".equals(status) && !"absent".equals(status)) {
            throw new ServiceException("INVALID_PARAMETER", "状态只能是present或者absent");
        }
        Signup signup = signupDao.find(activityId, userId);
        if (signup == null || !"signed".equals(signup.status)) {
            throw new ServiceException("NOT_SIGNED", "这个学生没有报名");
        }
        if ("present".equals(status)) {
            signupDao.setCheckin(signup.id, "present", LocalDateTime.now(), "teacher");
            notificationService.notify(userId, "attendance", "checkin", "签到状态修改",
                    "老师把你的活动「" + a.title + "」签到状态改成了签到", a, false, false);
        } else {
            signupDao.setCheckin(signup.id, "absent", null, "teacher");
            notificationService.notify(userId, "attendance", "checkin", "签到状态修改",
                    "老师把你的活动「" + a.title + "」签到状态改成了缺勤，请重新签到",
                    a, true, true);
        }
    }

    //管理员强制改成签到或者缺勤
    public void adminSetStatus(int activityId, String userId, String status) {
        if (!"present".equals(status) && !"absent".equals(status)) {
            throw new ServiceException("INVALID_PARAMETER", "状态只能是present或者absent");
        }
        if (activityDao.findById(activityId) == null) {
            throw new ServiceException("NOT_FOUND", "活动不存在");
        }
        Signup signup = signupDao.find(activityId, userId);
        if (signup == null || !"signed".equals(signup.status)) {
            throw new ServiceException("NOT_SIGNED", "这个学生没有报名");
        }
        if ("absent".equals(status)) {
            signupDao.setCheckin(signup.id, "absent", null, "admin");
        } else {
            signupDao.setCheckin(signup.id, "present", LocalDateTime.now(), "admin");
        }
    }

    public String phaseOf(Activity a, LocalDateTime now) {
        if (now.isBefore(a.startTime)) {
            return "signup";
        }
        if (now.isAfter(a.endTime)) {
            return "ended";
        }
        return "ongoing";
    }

    private Activity requireOwn(User teacher, int activityId) {
        Activity a = activityDao.findById(activityId);
        if (a == null) {
            throw new ServiceException("NOT_FOUND", "活动不存在");
        }
        if (!a.createBy.equals(teacher.userId)) {
            throw new ServiceException("FORBIDDEN", "只能操作自己发布的活动");
        }
        return a;
    }
}
