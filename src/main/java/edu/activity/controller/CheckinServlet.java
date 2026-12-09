package edu.activity.controller;

import edu.activity.model.User;
import edu.activity.service.ServiceException;
import edu.activity.service.SignupService;
import edu.activity.util.Json;
import edu.activity.util.Params;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet("/api/checkin")
public class CheckinServlet extends ApiServlet {

    private final SignupService signupService = new SignupService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        request.setCharacterEncoding("UTF-8");
        User user = loginUser(request, response);
        if (user == null) {
            return;
        }
        if (user.isAdmin()) {
            Json.write(response, 403, Json.fail("FORBIDDEN", "管理员不能签到"));
            return;
        }
        int activityId = Params.getInt(request, "activityId");
        String code = Params.get(request, "code");
        if (activityId <= 0 || code.isEmpty()) {
            Json.write(response, 400, Json.fail("INVALID_PARAMETER", "请填写签到码"));
            return;
        }
        try {
            signupService.checkin(user, activityId, code);
            Json.write(response, 200, Json.ok("签到成功"));
        } catch (ServiceException e) {
            fail(response, e);
        } catch (Exception e) {
            serverError(response, e);
        }
    }
}
