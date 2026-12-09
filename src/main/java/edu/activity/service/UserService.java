package edu.activity.service;

import edu.activity.dao.UserDao;
import edu.activity.model.User;

public class UserService {

    private final UserDao userDao = new UserDao();

    public User login(String userId, String password) {
        if (userId.isEmpty() || password.isEmpty()) {
            throw new ServiceException("INVALID_PARAMETER", "请输入用户ID和密码");
        }
        User user = userDao.findByUserId(userId);
        if (user == null || !user.password.equals(password)) {
            throw new ServiceException("INVALID_CREDENTIALS", "用户ID或密码错误");
        }
        //密码不放进session
        user.password = null;
        return user;
    }

    public void register(String userId, String password, String role) {
        checkUserId(userId);
        checkPassword(password);
        if (!"student".equals(role) && !"teacher".equals(role)) {
            throw new ServiceException("ROLE_INVALID", "只能注册学生或者老师账号");
        }
        if (userDao.findByUserId(userId) != null) {
            throw new ServiceException("USER_ID_EXISTS", "这个用户ID已经被注册了");
        }
        userDao.insert(userId, password, userId, role);
    }

    //学生和老师改自己的昵称
    public User updateNickname(User user, String realName) {
        if (realName.isEmpty() || realName.length() > 50) {
            throw new ServiceException("INVALID_PARAMETER", "昵称不能为空且不能超过50个字");
        }
        userDao.updateRealName(user.userId, realName);
        user.realName = realName;
        return user;
    }

    public void changePassword(User user, String oldPassword, String newPassword) {
        if (oldPassword.isEmpty() || newPassword.isEmpty()) {
            throw new ServiceException("INVALID_PARAMETER", "原密码和新密码都要填");
        }
        User account = userDao.findByUserId(user.userId);
        if (account == null || !account.password.equals(oldPassword)) {
            throw new ServiceException("OLD_PASSWORD_WRONG", "原密码不正确");
        }
        checkPassword(newPassword);
        userDao.updatePassword(user.userId, newPassword);
    }

    public User updateAllowPull(User user, boolean allowPull) {
        userDao.updateAllowPull(user.userId, allowPull);
        user.allowPull = allowPull;
        return user;
    }

    static void checkUserId(String userId) {
        if (!userId.matches("[A-Za-z0-9_]{3,32}")) {
            throw new ServiceException("INVALID_PARAMETER", "用户ID只能是3到32位字母数字下划线");
        }
    }

    static void checkPassword(String password) {
        if (password.length() < 4 || password.length() > 32) {
            throw new ServiceException("INVALID_PARAMETER", "密码长度要在4到32位之间");
        }
    }
}
