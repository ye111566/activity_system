package edu.activity.controller;

import edu.activity.model.Activity;
import edu.activity.model.User;
import edu.activity.service.ActivityService;
import edu.activity.service.ServiceException;
import edu.activity.util.Json;
import edu.activity.util.Params;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

@WebServlet("/api/admin/activities")
public class AdminActivityServlet extends ApiServlet {

    private final ActivityService activityService = new ActivityService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        User admin = adminUser(request, response);
        if (admin == null) {
            return;
        }
        try {
            List<Activity> list = activityService.listForAdmin();
            Json.write(response, 200, Json.ok("查询成功", Json.activities(list, false)));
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
            int id = Params.getInt(request, "id");
            if (!"delete".equals(Params.get(request, "action")) || id <= 0) {
                throw new ServiceException("INVALID_PARAMETER", "参数不正确");
            }
            activityService.adminDelete(id);
            Json.write(response, 200, Json.ok("活动已删除"));
        } catch (ServiceException e) {
            fail(response, e);
        } catch (Exception e) {
            serverError(response, e);
        }
    }
}
