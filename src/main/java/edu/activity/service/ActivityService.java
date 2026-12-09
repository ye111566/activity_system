package edu.activity.service;

import edu.activity.dao.ActivityDao;
import edu.activity.dao.CheckinSessionDao;
import edu.activity.dao.SignupDao;
import edu.activity.model.Activity;
import edu.activity.model.CheckinSession;
import edu.activity.model.Signup;
import edu.activity.model.User;

import java.time.LocalDateTime;
import java.util.List;

public class ActivityService {

    private final ActivityDao activityDao = new ActivityDao();
    private final SignupDao signupDao = new SignupDao();
    private final CheckinSessionDao sessionDao = new CheckinSessionDao();

    public List<Activity> listForStudent(String keyword, User me) {
        List<Activity> list = activityDao.findAll(keyword);
        LocalDateTime now = LocalDateTime.now();
        for (Activity a : list) {
            fillCommon(a, now);
            fillStudent(a, me, now);
        }
        return list;
    }

    public Activity detailForStudent(int id, User me) {
        Activity a = activityDao.findById(id);
        if (a == null) {
            throw new ServiceException("NOT_FOUND", "活动不存在");
        }
        LocalDateTime now = LocalDateTime.now();
        fillCommon(a, now);
        fillStudent(a, me, now);
        a.participants = signupDao.listParticipantNames(id);
        return a;
    }

    public List<Activity> listForTeacher(String teacherId) {
        List<Activity> list = activityDao.findByTeacher(teacherId);
        LocalDateTime now = LocalDateTime.now();
        for (Activity a : list) {
            fillCommon(a, now);
        }
        return list;
    }

    public List<Activity> listForAdmin() {
        List<Activity> list = activityDao.findAll("");
        LocalDateTime now = LocalDateTime.now();
        for (Activity a : list) {
            fillCommon(a, now);
        }
        return list;
    }

    //新增或修改活动,id大于0就是修改
    public void save(User teacher, Activity a) {
        check(a);
        LocalDateTime now = LocalDateTime.now();
        if (!a.startTime.isAfter(now)) {
            throw new ServiceException("INVALID_PARAMETER", "活动开始时间要晚于当前时间");
        }
        if (a.id > 0) {
            Activity old = activityDao.findById(a.id);
            if (old == null) {
                throw new ServiceException("NOT_FOUND", "活动不存在");
            }
            if (!old.createBy.equals(teacher.userId)) {
                throw new ServiceException("FORBIDDEN", "只能修改自己发布的活动");
            }
            if (!"signup".equals(phaseOf(old, now))) {
                throw new ServiceException("FORBIDDEN", "活动已经开始,不能再修改活动");
            }
            int signed = signupDao.countSigned(a.id);
            if (a.capacity < signed) {
                throw new ServiceException("INVALID_PARAMETER", "容量不能小于已报名人数" + signed);
            }
            activityDao.update(a);
        } else {
            a.createBy = teacher.userId;
            a.createTime = now;
            activityDao.insert(a);
        }
    }

    public void delete(User teacher, int id) {
        Activity a = activityDao.findById(id);
        if (a == null) {
            throw new ServiceException("NOT_FOUND", "活动不存在");
        }
        if (!a.createBy.equals(teacher.userId)) {
            throw new ServiceException("FORBIDDEN", "只能删除自己发布的活动");
        }
        if (!"signup".equals(phaseOf(a, LocalDateTime.now()))) {
            throw new ServiceException("FORBIDDEN", "活动已经开始,不能删除活动");
        }
        activityDao.delete(id);
    }

    public void adminDelete(int id) {
        if (activityDao.findById(id) == null) {
            throw new ServiceException("NOT_FOUND", "活动不存在");
        }
        activityDao.delete(id);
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

    private void check(Activity a) {
        if (a.title.isEmpty() || a.title.length() > 100) {
            throw new ServiceException("INVALID_PARAMETER", "活动名称不能为空且不能超过100个字");
        }
        if (a.category.isEmpty() || a.category.length() > 20) {
            throw new ServiceException("INVALID_PARAMETER", "请选择活动类型");
        }
        if (a.location.isEmpty() || a.location.length() > 100) {
            throw new ServiceException("INVALID_PARAMETER", "地点不能为空且不能超过100个字");
        }
        if (a.description != null && a.description.length() > 500) {
            throw new ServiceException("INVALID_PARAMETER", "活动简介不能超过500个字");
        }
        if (a.capacity <= 0) {
            throw new ServiceException("INVALID_PARAMETER", "人数上限必须是正整数");
        }
        if (a.startTime == null || a.endTime == null) {
            throw new ServiceException("INVALID_PARAMETER", "活动时间不能为空");
        }
        if (!a.startTime.isBefore(a.endTime)) {
            throw new ServiceException("INVALID_PARAMETER", "活动结束时间必须晚于开始时间");
        }
    }

    private void fillCommon(Activity a, LocalDateTime now) {
        a.phase = phaseOf(a, now);
        a.ended = "ended".equals(a.phase);

        CheckinSession active = sessionDao.findActive(a.id);
        if (active != null) {
            a.activeSessionId = active.id;
            a.activeSessionEnd = active.endTime;
            a.activeSessionCode = active.code;
        }
        a.checkinOpen = active != null && "ongoing".equals(a.phase);

        CheckinSession latest = sessionDao.findLatest(a.id);
        if (latest != null) {
            a.latestSessionId = latest.id;
            a.latestSessionCode = latest.code;
            a.latestSessionStart = latest.startTime;
            a.latestSessionEnd = latest.endTime;
            a.latestSessionActive = !"ended".equals(a.phase)
                    && !now.isBefore(latest.startTime) && !now.isAfter(latest.endTime);
        }
    }

    private void fillStudent(Activity a, User me, LocalDateTime now) {
        a.signupOpen = "signup".equals(a.phase) && a.remaining() > 0;
        Signup signup = signupDao.find(a.id, me.userId);
        if (signup != null) {
            a.myStatus = signup.status;
            a.myCheckinStatus = signup.checkinStatus;
            a.myCheckinTime = signup.checkinTime;
        }
    }
}
