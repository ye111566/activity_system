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
    private final MessageService messageService = new MessageService();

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
                messageService.autoAbsent(a, signup);
            }
            int present = signupDao.countPresent(a.id);
            int absent = unchecked.size();
            if (present > 0 || absent > 0) {
                messageService.sessionEnded(a, present, absent);
            }
        }
    }
}
