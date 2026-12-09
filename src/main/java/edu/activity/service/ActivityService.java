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
        return a;
    }

    public List<Activity> listForTeacher(String username) {
        List<Activity> list = activityDao.findByTeacher(username);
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
        if (a.id > 0) {
            Activity old = activityDao.findById(a.id);
            if (old == null) {
                throw new ServiceException("NOT_FOUND", "活动不存在");
            }
            if (!old.createBy.equals(teacher.username)) {
                throw new ServiceException("FORBIDDEN", "只能修改自己发布的活动");
            }
            int signed = signupDao.countSigned(a.id);
            if (a.capacity < signed) {
                throw new ServiceException("INVALID_PARAMETER", "容量不能小于已报名人数" + signed);
            }
            activityDao.update(a);
        } else {
            a.createBy = teacher.username;
            a.createTime = LocalDateTime.now();
            activityDao.insert(a);
        }
    }

    public void delete(User teacher, int id) {
        Activity a = activityDao.findById(id);
        if (a == null) {
            throw new ServiceException("NOT_FOUND", "活动不存在");
        }
        if (!a.createBy.equals(teacher.username)) {
            throw new ServiceException("FORBIDDEN", "只能删除自己发布的活动");
        }
        activityDao.delete(id);
    }

    public void adminDelete(int id) {
        if (activityDao.findById(id) == null) {
            throw new ServiceException("NOT_FOUND", "活动不存在");
        }
        activityDao.delete(id);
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
        if (a.startTime == null || a.endTime == null || a.signStart == null || a.signEnd == null) {
            throw new ServiceException("INVALID_PARAMETER", "活动时间不能为空");
        }
        if (a.signStart.isAfter(a.signEnd)) {
            throw new ServiceException("INVALID_PARAMETER", "报名开始时间不能晚于结束时间");
        }
        if (a.signEnd.isAfter(a.startTime)) {
            throw new ServiceException("INVALID_PARAMETER", "报名截止时间不能晚于活动开始时间");
        }
        if (!a.startTime.isBefore(a.endTime)) {
            throw new ServiceException("INVALID_PARAMETER", "活动结束时间必须晚于开始时间");
        }
    }

    private void fillCommon(Activity a, LocalDateTime now) {
        a.ended = now.isAfter(a.endTime);
        CheckinSession session = sessionDao.findActive(a.id);
        if (session != null) {
            a.activeSessionId = session.id;
            a.activeSessionEnd = session.endTime;
            a.activeSessionCode = session.code;
            a.checkinOpen = true;
        }
    }

    private void fillStudent(Activity a, User me, LocalDateTime now) {
        a.signupOpen = !now.isBefore(a.signStart) && !now.isAfter(a.signEnd)
                && a.remaining() > 0;
        Signup signup = signupDao.find(a.id, me.username);
        if (signup != null) {
            a.myStatus = signup.status;
            a.myCheckinStatus = signup.checkinStatus;
            a.myCheckinTime = signup.checkinTime;
        }
    }
}
