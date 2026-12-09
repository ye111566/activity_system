package edu.activity.service;

import edu.activity.dao.UserDao;
import edu.activity.model.User;

public class UserService {

    private final UserDao userDao = new UserDao();

    public User login(String username, String password) {
        if (username.isEmpty() || password.isEmpty()) {
            throw new ServiceException("INVALID_PARAMETER", "请输入用户名和密码");
        }
        User user = userDao.findByUsername(username);
        if (user == null || !user.password.equals(password)) {
            throw new ServiceException("INVALID_CREDENTIALS", "用户名或密码错误");
        }
        //密码不放进session
        user.password = null;
        return user;
    }

    public void register(String username, String password, String role) {
        checkUsername(username);
        checkPassword(password);
        if (!"student".equals(role) && !"teacher".equals(role)) {
            throw new ServiceException("ROLE_INVALID", "只能注册学生或者老师账号");
        }
        if (userDao.findByUsername(username) != null) {
            throw new ServiceException("USERNAME_EXISTS", "这个用户名已经被注册了");
        }
        userDao.insert(username, password, username, role);
    }

    static void checkUsername(String username) {
        if (!username.matches("[A-Za-z0-9_]{3,32}")) {
            throw new ServiceException("INVALID_PARAMETER", "用户名只能是3到32位字母数字下划线");
        }
    }

    static void checkPassword(String password) {
        if (password.length() < 4 || password.length() > 32) {
            throw new ServiceException("INVALID_PARAMETER", "密码长度要在4到32位之间");
        }
    }
}
