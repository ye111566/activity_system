package edu.activity.controller;

import edu.activity.model.Signup;
import edu.activity.model.User;
import edu.activity.service.ServiceException;
import edu.activity.service.SignupService;
import edu.activity.util.Json;
import edu.activity.util.Params;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

@WebServlet("/api/signups")
public class SignupServlet extends ApiServlet {

    private final SignupService signupService = new SignupService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        User user = loginUser(request, response);
        if (user == null) {
            return;
        }
        try {
            List<Signup> list = signupService.mySignups(user.username);
            Json.write(response, 200, Json.ok("查询成功", Json.signups(list)));
        } catch (Exception e) {
            serverError(response, e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        request.setCharacterEncoding("UTF-8");
        User user = loginUser(request, response);
        if (user == null) {
            return;
        }
        if (user.isAdmin()) {
            Json.write(response, 403, Json.fail("FORBIDDEN", "管理员不能报名活动"));
            return;
        }
        int activityId = Params.getInt(request, "activityId");
        if (activityId <= 0) {
            Json.write(response, 400, Json.fail("INVALID_PARAMETER", "活动参数不正确"));
            return;
        }
        try {
            String action = Params.get(request, "action");
            if ("cancel".equals(action)) {
                signupService.cancel(user, activityId);
                Json.write(response, 200, Json.ok("已取消报名"));
            } else {
                signupService.signup(user, activityId);
                Json.write(response, 200, Json.ok("报名成功"));
            }
        } catch (ServiceException e) {
            fail(response, e);
        } catch (Exception e) {
            serverError(response, e);
        }
    }
}
