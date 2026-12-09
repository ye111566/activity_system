package edu.activity.service;

import edu.activity.dao.ActivityDao;
import edu.activity.dao.SignupDao;
import edu.activity.dao.UserDao;
import edu.activity.model.Activity;
import edu.activity.model.Signup;
import edu.activity.model.User;

import java.time.LocalDateTime;
import java.util.List;

public class SignupService {

    private final ActivityDao activityDao = new ActivityDao();
    private final SignupDao signupDao = new SignupDao();
    private final UserDao userDao = new UserDao();
    private final NotificationService notificationService = new NotificationService();

    public String signup(User user, int activityId) {
        Activity a = activityDao.findById(activityId);
        if (a == null) {
            throw new ServiceException("NOT_FOUND", "活动不存在");
        }
        LocalDateTime now = LocalDateTime.now();
        if (!now.isBefore(a.startTime)) {
            throw new ServiceException("SIGNUP_CLOSED", "活动报名已经结束了");
        }
        Signup old = signupDao.find(activityId, user.userId);
        if (old != null) {
            if ("signed".equals(old.status)) {
                throw new ServiceException("ALREADY_SIGNED", "你已经报过名了");
            }
            if ("pending".equals(old.status)) {
                throw new ServiceException("ALREADY_APPLIED", "你的申请还在审核中");
            }
            if ("rejected".equals(old.status)) {
                throw new ServiceException("APPLY_REJECTED", "你的申请已经被拒绝了");
            }
        }
        if (signupDao.countSigned(activityId) >= a.capacity) {
            throw new ServiceException("FULL", "名额已满");
        }
        String status = a.needApply ? "pending" : "signed";
        if (old == null) {
            signupDao.insert(activityId, user.userId, now, status);
        } else {
            signupDao.reSignup(old.id, now, status);
        }
        if (a.needApply) {
            notificationService.notify(user.userId, "applied", "prepare", "申请已提交",
                    "你申请加入活动「" + a.title + "」，等待老师审核", a, false, false);
        } else {
            notificationService.notify(user.userId, "joined", "prepare", "加入活动",
                    "你加入了活动「" + a.title + "」", a, false, false);
        }
        return a.needApply ? "申请已提交,等待老师审核" : "报名成功";
    }

    public void cancel(User user, int activityId) {
        Activity a = activityDao.findById(activityId);
        if (a == null) {
            throw new ServiceException("NOT_FOUND", "活动不存在");
        }
        if (!LocalDateTime.now().isBefore(a.startTime)) {
            throw new ServiceException("CANCEL_CLOSED", "活动已经开始,不能退出");
        }
        Signup signup = signupDao.find(activityId, user.userId);
        if (signup == null || (!"signed".equals(signup.status) && !"pending".equals(signup.status))) {
            throw new ServiceException("NOT_SIGNED", "你没有报名这个活动");
        }
        signupDao.cancel(signup.id);
    }

    public List<Signup> mySignups(String userId) {
        return signupDao.listByUser(userId);
    }

    //老师在报名阶段加人 加进来就是已报名
    public void teacherAdd(User teacher, int activityId, String userId) {
        Activity a = requireOwn(teacher, activityId);
        requireSignupPhase(a);
        User student = userDao.findByUserId(userId);
        if (student == null || !student.isStudent()) {
            throw new ServiceException("NOT_FOUND", "学生不存在");
        }
        Signup old = signupDao.find(activityId, userId);
        if (old != null && ("signed".equals(old.status) || "pending".equals(old.status))) {
            throw new ServiceException("ALREADY_SIGNED", "这个学生已经在名单里了");
        }
        if (signupDao.countSigned(activityId) >= a.capacity) {
            throw new ServiceException("FULL", "名额已满");
        }
        if (old == null) {
            signupDao.insert(activityId, userId, LocalDateTime.now(), "signed");
        } else {
            signupDao.reSignup(old.id, LocalDateTime.now(), "signed");
        }
        notificationService.notify(userId, "joined", "prepare", "加入活动",
                "老师把你加入了活动「" + a.title + "」", a, false, false);
    }

    public void teacherRemove(User teacher, int activityId, String userId) {
        Activity a = requireOwn(teacher, activityId);
        requireSignupPhase(a);
        Signup signup = signupDao.find(activityId, userId);
        if (signup == null || (!"signed".equals(signup.status) && !"pending".equals(signup.status))) {
            throw new ServiceException("NOT_SIGNED", "名单里没有这个学生");
        }
        signupDao.delete(activityId, userId);
    }

    public void approve(User teacher, int activityId, String userId) {
        Activity a = requireOwn(teacher, activityId);
        requireSignupPhase(a);
        Signup signup = signupDao.find(activityId, userId);
        if (signup == null || !"pending".equals(signup.status)) {
            throw new ServiceException("INVALID_PARAMETER", "只有申请中的学生才能审核");
        }
        if (signupDao.countSigned(activityId) >= a.capacity) {
            throw new ServiceException("FULL", "名额已满");
        }
        signupDao.updateStatus(signup.id, "signed");
        notificationService.notify(userId, "approved", "prepare", "申请通过",
                "老师通过了你在「" + a.title + "」的申请，你已经加入活动", a, true, false);
    }

    public void reject(User teacher, int activityId, String userId) {
        Activity a = requireOwn(teacher, activityId);
        requireSignupPhase(a);
        Signup signup = signupDao.find(activityId, userId);
        if (signup == null || !"pending".equals(signup.status)) {
            throw new ServiceException("INVALID_PARAMETER", "只有申请中的学生才能审核");
        }
        signupDao.updateStatus(signup.id, "rejected");
    }

    public List<User> addableStudents(User teacher, int activityId) {
        requireOwn(teacher, activityId);
        return userDao.listAddableStudents(activityId);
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

    private void requireSignupPhase(Activity a) {
        if (!LocalDateTime.now().isBefore(a.startTime)) {
            throw new ServiceException("FORBIDDEN", "活动已经开始,名单不能改了");
        }
    }
}
