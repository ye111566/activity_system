package edu.activity.controller;

import edu.activity.model.User;
import edu.activity.service.ServiceException;
import edu.activity.service.UserService;
import edu.activity.util.Json;
import edu.activity.util.Params;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

//学生和老师的账户设置 昵称 密码 是否允许被拉进活动
@WebServlet("/api/profile")
public class ProfileServlet extends ApiServlet {

    private final UserService userService = new UserService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        User user = loginUser(request, response);
        if (user == null) {
            return;
        }
        Json.write(response, 200, Json.ok("查询成功", Json.user(user)));
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        request.setCharacterEncoding("UTF-8");
        User user = loginUser(request, response);
        if (user == null) {
            return;
        }
        if (!user.isStudent() && !user.isTeacher()) {
            Json.write(response, 403, Json.fail("FORBIDDEN", "管理员不能在这里改账户设置"));
            return;
        }
        try {
            String action = Params.get(request, "action");
            if ("password".equals(action)) {
                userService.changePassword(user, Params.get(request, "oldPassword"),
                        Params.get(request, "newPassword"));
                Json.write(response, 200, Json.ok("密码已修改"));
            } else if ("pull".equals(action)) {
                boolean allowPull = "1".equals(Params.get(request, "allowPull"));
                userService.updateAllowPull(user, allowPull);
                Json.write(response, 200, Json.ok("设置已保存", Json.user(user)));
            } else {
                User updated = userService.updateNickname(user, Params.get(request, "realName"));
                Json.write(response, 200, Json.ok("昵称已修改", Json.user(updated)));
            }
        } catch (ServiceException e) {
            fail(response, e);
        } catch (Exception e) {
            serverError(response, e);
        }
    }
}
