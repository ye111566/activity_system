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

        String name = nameOf(user);
        if (a.needApply) {
            notificationService.notify(user.userId, "applied", "prepare", "申请已提交",
                    "你申请加入活动「" + a.title + "」，等待老师审核", a, false, false);
            notificationService.notify(a.createBy, "applied", "prepare", "新的加入申请",
                    name + "申请加入活动「" + a.title + "」，请审核", a, true, false);
        } else {
            notificationService.notify(user.userId, "joined", "prepare", "加入活动",
                    "你加入了活动「" + a.title + "」", a, false, false);
            notificationService.notify(a.createBy, "joined", "prepare", "有人加入活动",
                    name + "加入了活动「" + a.title + "」", a, false, false);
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
        boolean pending = "pending".equals(signup.status);
        signupDao.cancel(signup.id);

        String name = nameOf(user);
        if (pending) {
            notificationService.notify(user.userId, "exited", "prepare", "撤回申请",
                    "你撤回了加入活动「" + a.title + "」的申请", a, false, false);
            notificationService.notify(a.createBy, "exited", "prepare", "有人撤回申请",
                    name + "撤回了加入活动「" + a.title + "」的申请", a, false, false);
        } else {
            notificationService.notify(user.userId, "exited", "prepare", "退出活动",
                    "你退出了活动「" + a.title + "」", a, false, false);
            notificationService.notify(a.createBy, "exited", "prepare", "有人退出活动",
                    name + "退出了活动「" + a.title + "」", a, false, false);
        }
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
        if (!student.allowPull) {
            throw new ServiceException("PULL_DISABLED", "这个学生关闭了被老师拉入活动的开关");
        }
        if (signupDao.countSigned(activityId) >= a.capacity) {
            throw new ServiceException("FULL", "名额已满");
        }
        if (old == null) {
            signupDao.insert(activityId, userId, LocalDateTime.now(), "signed");
        } else {
            signupDao.reSignup(old.id, LocalDateTime.now(), "signed");
        }
        String name = nameOf(student);
        notificationService.notify(userId, "joined", "prepare", "加入活动",
                "老师把你加入了活动「" + a.title + "」", a, false, false);
        notificationService.notify(teacher.userId, "joined", "prepare", "你加入了学生",
                "你把" + name + "加入了活动「" + a.title + "」", a, false, false);
    }

    public void teacherRemove(User teacher, int activityId, String userId) {
        Activity a = requireOwn(teacher, activityId);
        requireSignupPhase(a);
        Signup signup = signupDao.find(activityId, userId);
        if (signup == null || (!"signed".equals(signup.status) && !"pending".equals(signup.status))) {
            throw new ServiceException("NOT_SIGNED", "名单里没有这个学生");
        }
        User student = userDao.findByUserId(userId);
        String name = student == null ? userId : nameOf(student);
        signupDao.delete(activityId, userId);
        notificationService.notify(userId, "removed", "prepare", "移出活动",
                "老师把你移出了活动「" + a.title + "」", a, false, false);
        notificationService.notify(teacher.userId, "removed", "prepare", "你移出了学生",
                "你把" + name + "移出了活动「" + a.title + "」", a, false, false);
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

        User student = userDao.findByUserId(userId);
        String name = student == null ? userId : nameOf(student);
        notificationService.notify(userId, "approved", "prepare", "申请通过",
                "老师通过了你在「" + a.title + "」的申请，你已经加入活动", a, true, false);
        notificationService.notify(teacher.userId, "approved", "prepare", "你通过了申请",
                "你通过了" + name + "加入活动「" + a.title + "」的申请", a, false, false);
    }

    public void reject(User teacher, int activityId, String userId) {
        Activity a = requireOwn(teacher, activityId);
        requireSignupPhase(a);
        Signup signup = signupDao.find(activityId, userId);
        if (signup == null || !"pending".equals(signup.status)) {
            throw new ServiceException("INVALID_PARAMETER", "只有申请中的学生才能审核");
        }
        signupDao.updateStatus(signup.id, "rejected");

        User student = userDao.findByUserId(userId);
        String name = student == null ? userId : nameOf(student);
        notificationService.notify(userId, "rejected", "prepare", "申请被拒绝",
                "老师拒绝了你加入活动「" + a.title + "」的申请", a, true, false);
        notificationService.notify(teacher.userId, "rejected", "prepare", "你拒绝了申请",
                "你拒绝了" + name + "加入活动「" + a.title + "」的申请", a, false, false);
    }

    public List<User> addableStudents(User teacher, int activityId) {
        requireOwn(teacher, activityId);
        return userDao.listAddableStudents(activityId);
    }

    private String nameOf(User user) {
        return user.realName + "（" + user.userId + "）";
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
