package edu.activity.controller;

import edu.activity.model.User;
import edu.activity.service.ServiceException;
import edu.activity.util.Json;
import edu.activity.util.Sessions;

import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

//几个servlet共用的登录判断和异常处理
public abstract class ApiServlet extends HttpServlet {

    protected User loginUser(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        User user = Sessions.current(request);
        if (user == null) {
            Json.write(response, 401, Json.fail("UNAUTHORIZED", "请先登录"));
        }
        return user;
    }

    protected User adminUser(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        User user = loginUser(request, response);
        if (user == null) {
            return null;
        }
        if (!user.isAdmin()) {
            Json.write(response, 403, Json.fail("FORBIDDEN", "只有管理员可以操作"));
            return null;
        }
        return user;
    }

    protected void fail(HttpServletResponse response, ServiceException e) throws IOException {
        int status = "INVALID_CREDENTIALS".equals(e.getCode()) ? 401 : 400;
        Json.write(response, status, Json.fail(e.getCode(), e.getMessage()));
    }

    protected void serverError(HttpServletResponse response, Exception e) throws IOException {
        log("接口处理失败", e);
        Json.write(response, 500, Json.fail("INTERNAL_ERROR", "服务器内部错误"));
    }
}
