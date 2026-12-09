package edu.activity.service;

import edu.activity.dao.UserDao;
import edu.activity.model.User;

import java.util.List;

public class AdminUserService {

    private final UserDao userDao = new UserDao();

    public List<User> list(String role) {
        return userDao.list(role);
    }

    public void create(String userId, String password, String realName, String role) {
        if (!"student".equals(role) && !"teacher".equals(role)) {
            throw new ServiceException("ROLE_INVALID", "只能创建学生或者老师账号");
        }
        UserService.checkUserId(userId);
        UserService.checkPassword(password);
        if (userDao.findByUserId(userId) != null) {
            throw new ServiceException("USER_ID_EXISTS", "这个用户ID已经存在了");
        }
        String name = realName.isEmpty() ? userId : realName;
        checkName(name);
        userDao.insert(userId, password, name, role);
    }

    //密码留空就是不改
    public void update(String userId, String password, String realName) {
        User user = userDao.findByUserId(userId);
        if (user == null) {
            throw new ServiceException("NOT_FOUND", "账号不存在");
        }
        if (user.isAdmin()) {
            throw new ServiceException("FORBIDDEN", "不能修改管理员账号");
        }
        String newPassword = user.password;
        if (!password.isEmpty()) {
            UserService.checkPassword(password);
            newPassword = password;
        }
        String newName = realName.isEmpty() ? user.realName : realName;
        checkName(newName);
        userDao.update(userId, newPassword, newName);
    }

    public void delete(String userId) {
        User user = userDao.findByUserId(userId);
        if (user == null) {
            throw new ServiceException("NOT_FOUND", "账号不存在");
        }
        if (user.isAdmin()) {
            throw new ServiceException("FORBIDDEN", "不能删除管理员账号");
        }
        //外键是级联的 老师删掉以后他的活动报名签到也会一起删
        userDao.delete(userId);
    }

    private void checkName(String realName) {
        if (realName.isEmpty() || realName.length() > 50) {
            throw new ServiceException("INVALID_PARAMETER", "昵称不能为空且不能超过50个字");
        }
    }
}
