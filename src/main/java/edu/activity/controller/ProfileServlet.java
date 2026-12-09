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

@WebServlet("/api/profile")
public class ProfileServlet extends ApiServlet {

    private final UserService userService = new UserService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        request.setCharacterEncoding("UTF-8");
        User user = loginUser(request, response);
        if (user == null) {
            return;
        }
        if (!user.isStudent() && !user.isTeacher()) {
            Json.write(response, 403, Json.fail("FORBIDDEN", "管理员不能在这里改昵称"));
            return;
        }
        try {
            User updated = userService.updateNickname(user, Params.get(request, "realName"));
            Json.write(response, 200, Json.ok("昵称已修改", Json.user(updated)));
        } catch (ServiceException e) {
            fail(response, e);
        } catch (Exception e) {
            serverError(response, e);
        }
    }
}
