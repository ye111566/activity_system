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
        if (a.cancelled()) {
            throw new ServiceException("CANCELLED", "活动已取消");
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

    public void checkin(User user, int activityId, String code) {
        Activity a = activityDao.findById(activityId);
        if (a == null || a.cancelled()) {
            throw new ServiceException("NOT_FOUND", "活动不存在或已取消");
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(a.startTime.minusMinutes(30)) || now.isAfter(a.endTime)) {
            throw new ServiceException("CHECKIN_CLOSED", "当前不在签到时间内");
        }
        if (!a.signCode.equals(code)) {
            throw new ServiceException("BAD_CODE", "签到码不正确");
        }
        Signup signup = signupDao.find(activityId, user.username);
        if (signup == null || !"signed".equals(signup.status)) {
            throw new ServiceException("NOT_SIGNED", "你还没有报名这个活动");
        }
        if (signup.checkinTime != null) {
            throw new ServiceException("ALREADY_CHECKED", "你已经签到过了");
        }
        signupDao.checkin(signup.id, "code", now);
    }

    //管理员后台补签,不校验签到码和时间
    public void adminCheckin(int activityId, String username) {
        Activity a = activityDao.findById(activityId);
        if (a == null || a.cancelled()) {
            throw new ServiceException("NOT_FOUND", "活动不存在或已取消");
        }
        Signup signup = signupDao.find(activityId, username);
        if (signup == null || !"signed".equals(signup.status)) {
            throw new ServiceException("NOT_SIGNED", "该用户没有报名这个活动");
        }
        if (signup.checkinTime != null) {
            throw new ServiceException("ALREADY_CHECKED", "该用户已经签到过了");
        }
        signupDao.checkin(signup.id, "admin", LocalDateTime.now());
    }

    public List<Signup> mySignups(String username) {
        return signupDao.listByUser(username);
    }

    public List<Signup> activitySignups(int activityId) {
        Activity a = activityDao.findById(activityId);
        if (a == null) {
            throw new ServiceException("NOT_FOUND", "活动不存在");
        }
        return signupDao.listByActivity(activityId);
    }
}
