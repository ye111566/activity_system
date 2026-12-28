package edu.activity.service;

import edu.activity.dao.ActivityDao;
import edu.activity.dao.NotificationDao;
import edu.activity.dao.SignupDao;
import edu.activity.dao.UserDao;
import edu.activity.model.Activity;
import edu.activity.model.Signup;
import edu.activity.model.User;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

public class SignupService {

    private final ActivityDao activityDao = new ActivityDao();
    private final SignupDao signupDao = new SignupDao();
    private final UserDao userDao = new UserDao();
    private final NotificationDao notificationDao = new NotificationDao();
    private final MessageService messageService = new MessageService();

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
            messageService.applySubmitted(a, user);
        } else {
            messageService.joined(a, user, false);
            remindStartIfNeeded(a, user.userId);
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
        messageService.exited(a, user, pending);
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
        messageService.joined(a, student, true);
        remindStartIfNeeded(a, userId);
    }

    public void teacherRemove(User teacher, int activityId, String userId) {
        Activity a = requireOwn(teacher, activityId);
        requireSignupPhase(a);
        Signup signup = signupDao.find(activityId, userId);
        if (signup == null || (!"signed".equals(signup.status) && !"pending".equals(signup.status))) {
            throw new ServiceException("NOT_SIGNED", "名单里没有这个学生");
        }
        User student = userDao.findByUserId(userId);
        if (student == null) {
            throw new ServiceException("NOT_FOUND", "学生不存在");
        }
        signupDao.delete(activityId, userId);
        messageService.removedByTeacher(a, student);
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
        User student = userDao.findByUserId(userId);
        if (student == null) {
            throw new ServiceException("NOT_FOUND", "学生不存在");
        }
        signupDao.updateStatus(signup.id, "signed");
        messageService.approved(a, student);
        remindStartIfNeeded(a, userId);
    }

    public void reject(User teacher, int activityId, String userId) {
        Activity a = requireOwn(teacher, activityId);
        requireSignupPhase(a);
        Signup signup = signupDao.find(activityId, userId);
        if (signup == null || !"pending".equals(signup.status)) {
            throw new ServiceException("INVALID_PARAMETER", "只有申请中的学生才能审核");
        }
        User student = userDao.findByUserId(userId);
        if (student == null) {
            throw new ServiceException("NOT_FOUND", "学生不存在");
        }
        signupDao.updateStatus(signup.id, "rejected");
        messageService.rejected(a, student);
    }

    public List<User> addableStudents(User teacher, int activityId) {
        requireOwn(teacher, activityId);
        return userDao.listAddableStudents(activityId);
    }

    //活动开始提醒已经发过以后 老师又加人或者审核通过的时候 补发一条开始提醒
    private void remindStartIfNeeded(Activity activity, String userId) {
        if (!activity.startReminded) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        if (!now.isBefore(activity.startTime)
                || activity.startTime.isAfter(now.plusMinutes(30))) {
            return;
        }
        if (notificationDao.hasStartReminder(userId, activity.id)) {
            return;
        }
        messageService.activityStartReminder(activity, Collections.singletonList(userId));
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
