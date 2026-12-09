package edu.activity.service;

import edu.activity.dao.NotificationDao;
import edu.activity.model.Activity;
import edu.activity.model.Notification;

import java.util.List;

public class NotificationService {

    private final NotificationDao notificationDao = new NotificationDao();

    public void notify(String userId, String type, String category, String title, String content,
                       Activity activity, boolean alert, boolean openCheckin) {
        Integer activityId = activity == null ? null : activity.id;
        String activityTitle = activity == null ? null : activity.title;
        notificationDao.insert(userId, activityId, activityTitle, type, category, title, content,
                alert, openCheckin);
    }

    public List<Notification> list(String userId) {
        return notificationDao.listByUser(userId);
    }

    public List<Notification> claimPending(String userId) {
        return notificationDao.claimPending(userId);
    }
}
