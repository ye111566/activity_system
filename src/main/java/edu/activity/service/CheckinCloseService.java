package edu.activity.service;

import edu.activity.dao.ActivityDao;
import edu.activity.dao.CheckinSessionDao;
import edu.activity.dao.SignupDao;
import edu.activity.model.Activity;
import edu.activity.model.CheckinSession;
import edu.activity.model.Signup;

import java.util.List;

//签到结束后把没签到的人标记成缺勤 再给学生和老师发消息
public class CheckinCloseService {

    private final ActivityDao activityDao = new ActivityDao();
    private final SignupDao signupDao = new SignupDao();
    private final CheckinSessionDao sessionDao = new CheckinSessionDao();
    private final NotificationService notificationService = new NotificationService();

    public void closeExpired() {
        for (CheckinSession session : sessionDao.findExpiredUnclosed()) {
            if (!sessionDao.closeIfUnclosed(session.id)) {
                continue;
            }
            Activity a = activityDao.findById(session.activityId);
            if (a == null) {
                continue;
            }
            //如果老师又发布了新的签到 就先不标缺勤 等新签到结束再算
            if (sessionDao.findActive(a.id) != null) {
                continue;
            }
            List<Signup> unchecked = signupDao.listUnchecked(a.id);
            for (Signup signup : unchecked) {
                signupDao.setCheckin(signup.id, "absent", null, "system");
                notificationService.notify(signup.userId, "attendance", "checkin", "签到缺勤",
                        "活动「" + a.title + "」的签到已经结束，你没有签到，被记为缺勤",
                        a, true, false);
            }
            int present = signupDao.countPresent(a.id);
            int absent = unchecked.size();
            if (present > 0 || absent > 0) {
                notificationService.notify(a.createBy, "attendance", "checkin", "签到结束",
                        "活动「" + a.title + "」的签到结束，已签到" + present + "人，缺勤" + absent + "人",
                        a, false, false);
            }
        }
    }
}
