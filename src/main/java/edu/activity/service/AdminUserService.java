package edu.activity.service;

import edu.activity.dao.UserDao;
import edu.activity.model.User;

import java.util.List;

public class AdminUserService {

    private final UserDao userDao = new UserDao();

    public List<User> list(String role) {
        return userDao.list(role);
    }

    public void create(String username, String password, String realName, String role) {
        if (!"student".equals(role) && !"teacher".equals(role)) {
            throw new ServiceException("ROLE_INVALID", "只能创建学生或者老师账号");
        }
        UserService.checkUsername(username);
        UserService.checkPassword(password);
        if (userDao.findByUsername(username) != null) {
            throw new ServiceException("USERNAME_EXISTS", "这个用户名已经存在了");
        }
        String name = realName.isEmpty() ? username : realName;
        checkName(name);
        userDao.insert(username, password, name, role);
    }

    //密码留空就是不改
    public void update(String username, String password, String realName) {
        User user = userDao.findByUsername(username);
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
        userDao.update(username, newPassword, newName);
    }

    public void delete(String username) {
        User user = userDao.findByUsername(username);
        if (user == null) {
            throw new ServiceException("NOT_FOUND", "账号不存在");
        }
        if (user.isAdmin()) {
            throw new ServiceException("FORBIDDEN", "不能删除管理员账号");
        }
        //外键是级联的 老师删掉以后他的活动报名签到也会一起删
        userDao.delete(username);
    }

    private void checkName(String realName) {
        if (realName.isEmpty() || realName.length() > 50) {
            throw new ServiceException("INVALID_PARAMETER", "昵称不能为空且不能超过50个字");
        }
    }
}
