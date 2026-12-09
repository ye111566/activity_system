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
}
