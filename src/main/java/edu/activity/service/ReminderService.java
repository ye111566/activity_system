package edu.activity.service;

import edu.activity.dao.ActivityDao;
import edu.activity.dao.CheckinSessionDao;
import edu.activity.dao.SignupDao;
import edu.activity.model.Activity;
import edu.activity.model.CheckinSession;

import java.util.List;

//活动开始前30分钟提醒已报名学生 签到结束前5分钟提醒还没签到的人
public class ReminderService {

    private final ActivityDao activityDao = new ActivityDao();
    private final CheckinSessionDao sessionDao = new CheckinSessionDao();
    private final SignupDao signupDao = new SignupDao();
    private final MessageService messageService = new MessageService();

    public void sendDueReminders() {
        sendStartReminders();
        sendCheckinEndReminders();
    }

    private void sendStartReminders() {
        for (Activity activity : activityDao.findStartRemindable()) {
            if (!activityDao.claimStartReminder(activity.id)) {
                continue;
            }
            List<String> userIds = signupDao.listSignedUserIds(activity.id);
            if (!userIds.isEmpty()) {
                messageService.activityStartReminder(activity, userIds);
            }
        }
    }

    private void sendCheckinEndReminders() {
        for (CheckinSession session : sessionDao.findEndRemindable()) {
            if (!sessionDao.claimEndReminder(session.id)) {
                continue;
            }
            Activity activity = activityDao.findById(session.activityId);
            if (activity == null) {
                continue;
            }
            List<String> userIds = signupDao.listCheckinUsers(session.activityId);
            if (!userIds.isEmpty()) {
                messageService.checkinEndReminder(activity, session, userIds);
            }
        }
    }
}
