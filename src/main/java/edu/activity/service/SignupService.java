package edu.activity.service;

import edu.activity.dao.ActivityDao;
import edu.activity.dao.SignupDao;
import edu.activity.model.Activity;
import edu.activity.model.Signup;
import edu.activity.model.User;

import java.time.LocalDateTime;
import java.util.List;

public class SignupService {

    private final ActivityDao activityDao = new ActivityDao();
    private final SignupDao signupDao = new SignupDao();

    public void signup(User user, int activityId) {
        Activity a = activityDao.findById(activityId);
        if (a == null) {
            throw new ServiceException("NOT_FOUND", "活动不存在");
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(a.signStart) || now.isAfter(a.signEnd)) {
            throw new ServiceException("SIGNUP_CLOSED", "当前不在报名时间内");
        }
        Signup old = signupDao.find(activityId, user.username);
        if (old != null && "signed".equals(old.status)) {
            throw new ServiceException("ALREADY_SIGNED", "你已经报过名了");
        }
        if (signupDao.countSigned(activityId) >= a.capacity) {
            throw new ServiceException("FULL", "名额已满");
        }
        if (old == null) {
            signupDao.insert(activityId, user.username, now);
        } else {
            signupDao.reSignup(old.id, now);
        }
    }

    public void cancel(User user, int activityId) {
        Activity a = activityDao.findById(activityId);
        if (a == null) {
            throw new ServiceException("NOT_FOUND", "活动不存在");
        }
        Signup signup = signupDao.find(activityId, user.username);
        if (signup == null || !"signed".equals(signup.status)) {
            throw new ServiceException("NOT_SIGNED", "你没有报名这个活动");
        }
        if (LocalDateTime.now().isAfter(a.startTime)) {
            throw new ServiceException("CANCEL_CLOSED", "活动已经开始不能取消");
        }
        signupDao.cancel(signup.id);
    }

    public List<Signup> mySignups(String username) {
        return signupDao.listByUser(username);
    }
}
