package edu.activity.controller;

import edu.activity.model.Signup;
import edu.activity.model.User;
import edu.activity.service.CheckinService;
import edu.activity.service.ServiceException;
import edu.activity.util.Json;
import edu.activity.util.Params;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

@WebServlet("/api/admin/signups")
public class AdminSignupServlet extends ApiServlet {

    private final CheckinService checkinService = new CheckinService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        User admin = adminUser(request, response);
        if (admin == null) {
            return;
        }
        int activityId = Params.getInt(request, "activityId");
        if (activityId <= 0) {
            Json.write(response, 400, Json.fail("INVALID_PARAMETER", "活动参数不正确"));
            return;
        }
        try {
            List<Signup> list = checkinService.adminAttendees(activityId);
            Json.write(response, 200, Json.ok("查询成功", Json.signups(list)));
        } catch (ServiceException e) {
            fail(response, e);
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
        int activityId = Params.getInt(request, "activityId");
        String username = Params.get(request, "username");
        if (activityId <= 0 || username.isEmpty()) {
            Json.write(response, 400, Json.fail("INVALID_PARAMETER", "参数不完整"));
            return;
        }
        try {
            checkinService.adminSetStatus(activityId, username, Params.get(request, "status"));
            Json.write(response, 200, Json.ok("签到状态已修改"));
        } catch (ServiceException e) {
            fail(response, e);
        } catch (Exception e) {
            serverError(response, e);
        }
    }
}
