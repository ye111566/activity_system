package edu.activity.service;

import edu.activity.dao.ActivityDao;
import edu.activity.dao.SignupDao;
import edu.activity.model.Activity;
import edu.activity.model.Signup;
import edu.activity.model.Stat;
import edu.activity.model.User;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

public class ActivityService {

    private final ActivityDao activityDao = new ActivityDao();
    private final SignupDao signupDao = new SignupDao();
    private final Random random = new Random();

    public List<Activity> list(String keyword, String status, User me) {
        List<Activity> list = activityDao.findAll(keyword, status);
        for (Activity a : list) {
            fill(a, me);
        }
        return list;
    }

    public Activity detail(int id, User me) {
        Activity a = activityDao.findById(id);
        if (a == null) {
            throw new ServiceException("NOT_FOUND", "活动不存在");
        }
        fill(a, me);
        return a;
    }

    //新增或修改活动,id大于0就是修改
    public void save(User admin, Activity a) {
        check(a);
        if (a.id > 0) {
            Activity old = activityDao.findById(a.id);
            if (old == null) {
                throw new ServiceException("NOT_FOUND", "活动不存在");
            }
            if (old.cancelled()) {
                throw new ServiceException("CANCELLED", "已取消的活动不能修改");
            }
            int signed = signupDao.countSigned(a.id);
            if (a.capacity < signed) {
                throw new ServiceException("INVALID_PARAMETER", "容量不能小于已报名人数" + signed);
            }
            activityDao.update(a);
        } else {
            a.status = "published";
            a.createBy = admin.username;
            a.createTime = LocalDateTime.now();
            activityDao.insert(a);
        }
    }

    public void cancel(int id) {
        Activity a = activityDao.findById(id);
        if (a == null) {
            throw new ServiceException("NOT_FOUND", "活动不存在");
        }
        if (a.cancelled()) {
            throw new ServiceException("CANCELLED", "活动已经取消过了");
        }
        activityDao.cancel(id);
    }

    public List<Stat> stats() {
        return signupDao.stats();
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
        if (!a.signStart.isBefore(a.signEnd) && !a.signStart.isEqual(a.signEnd)) {
            throw new ServiceException("INVALID_PARAMETER", "报名开始时间不能晚于结束时间");
        }
        if (a.signEnd.isAfter(a.startTime)) {
            throw new ServiceException("INVALID_PARAMETER", "报名截止时间不能晚于活动开始时间");
        }
        if (!a.startTime.isBefore(a.endTime)) {
            throw new ServiceException("INVALID_PARAMETER", "活动结束时间必须晚于开始时间");
        }
        if (a.signCode == null || a.signCode.isEmpty()) {
            a.signCode = String.valueOf(100000 + random.nextInt(900000));
        } else if (!a.signCode.matches("\\d{4,10}")) {
            throw new ServiceException("INVALID_PARAMETER", "签到码只能是4到10位数字");
        }
    }

    private void fill(Activity a, User me) {
        LocalDateTime now = LocalDateTime.now();
        a.ended = now.isAfter(a.endTime);
        a.signupOpen = !a.cancelled()
                && !now.isBefore(a.signStart)
                && !now.isAfter(a.signEnd)
                && a.remaining() > 0;
        a.checkinOpen = !a.cancelled()
                && !now.isBefore(a.startTime.minusMinutes(30))
                && !now.isAfter(a.endTime);
        if (me != null) {
            Signup signup = signupDao.find(a.id, me.username);
            if (signup != null) {
                a.myStatus = signup.status;
                a.myCheckinTime = signup.checkinTime;
            }
        }
    }
}
