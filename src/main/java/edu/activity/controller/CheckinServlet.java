package edu.activity.controller;

import edu.activity.model.User;
import edu.activity.service.CheckinService;
import edu.activity.service.ServiceException;
import edu.activity.util.Json;
import edu.activity.util.Params;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet("/api/checkin")
public class CheckinServlet extends ApiServlet {

    private final CheckinService checkinService = new CheckinService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        request.setCharacterEncoding("UTF-8");
        User user = studentUser(request, response);
        if (user == null) {
            return;
        }
        int activityId = Params.getInt(request, "activityId");
        String code = Params.get(request, "code");
        if (activityId <= 0 || !code.matches("\\d{4}")) {
            Json.write(response, 400, Json.fail("INVALID_PARAMETER", "请填写4位数字签到口令"));
            return;
        }
        try {
            checkinService.studentCheckin(user, activityId, code);
            Json.write(response, 200, Json.ok("签到成功"));
        } catch (ServiceException e) {
            fail(response, e);
        } catch (Exception e) {
            serverError(response, e);
        }
    }
}
