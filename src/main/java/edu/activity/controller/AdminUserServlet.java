package edu.activity.controller;

import edu.activity.model.User;
import edu.activity.service.AdminUserService;
import edu.activity.service.ServiceException;
import edu.activity.util.Json;
import edu.activity.util.Params;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet("/api/admin/users")
public class AdminUserServlet extends ApiServlet {

    private final AdminUserService adminUserService = new AdminUserService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        User admin = adminUser(request, response);
        if (admin == null) {
            return;
        }
        try {
            Json.write(response, 200, Json.ok("查询成功",
                    Json.users(adminUserService.list(Params.get(request, "role")))));
        } catch (Exception e) {
            serverError(response, e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        request.setCharacterEncoding("UTF-8");
        User admin = adminUser(request, response);
        if (admin == null) {
            return;
        }
        try {
            String action = Params.get(request, "action");
            String username = Params.get(request, "username");
            if ("create".equals(action)) {
                adminUserService.create(username, Params.get(request, "password"),
                        Params.get(request, "realName"), Params.get(request, "role"));
                Json.write(response, 200, Json.ok("账号已创建"));
            } else if ("update".equals(action)) {
                adminUserService.update(username, Params.get(request, "password"),
                        Params.get(request, "realName"));
                Json.write(response, 200, Json.ok("账号已修改"));
            } else if ("delete".equals(action)) {
                adminUserService.delete(username);
                Json.write(response, 200, Json.ok("账号已删除"));
            } else {
                throw new ServiceException("INVALID_PARAMETER", "操作类型不正确");
            }
        } catch (ServiceException e) {
            fail(response, e);
        } catch (Exception e) {
            serverError(response, e);
        }
    }
}
