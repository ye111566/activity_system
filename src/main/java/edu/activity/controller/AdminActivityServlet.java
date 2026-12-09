package edu.activity.controller;

import edu.activity.model.Activity;
import edu.activity.model.User;
import edu.activity.service.ActivityService;
import edu.activity.service.ServiceException;
import edu.activity.util.Json;
import edu.activity.util.Params;
import edu.activity.util.Times;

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
            List<Activity> list = activityService.list(Params.get(request, "keyword"),
                    Params.get(request, "status"), admin);
            Json.write(response, 200, Json.ok("查询成功", Json.activities(list, true)));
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
            if (id < 0) {
                id = 0;
            }
            String action = Params.get(request, "action");
            if ("cancel".equals(action)) {
                if (id <= 0) {
                    throw new ServiceException("INVALID_PARAMETER", "活动参数不正确");
                }
                activityService.cancel(id);
                Json.write(response, 200, Json.ok("活动已取消"));
                return;
            }

            Activity a = new Activity();
            a.id = id;
            a.title = Params.get(request, "title");
            a.category = Params.get(request, "category");
            a.location = Params.get(request, "location");
            a.capacity = Params.getInt(request, "capacity");
            a.signCode = Params.get(request, "signCode");
            a.description = Params.get(request, "description");
            try {
                a.signStart = Times.parse(Params.get(request, "signStart"));
                a.signEnd = Times.parse(Params.get(request, "signEnd"));
                a.startTime = Times.parse(Params.get(request, "startTime"));
                a.endTime = Times.parse(Params.get(request, "endTime"));
            } catch (IllegalArgumentException e) {
                throw new ServiceException("INVALID_PARAMETER", "请填写完整的活动时间");
            }

            activityService.save(admin, a);
            Json.write(response, 200, Json.ok(id > 0 ? "修改成功" : "发布成功"));
        } catch (ServiceException e) {
            fail(response, e);
        } catch (Exception e) {
            serverError(response, e);
        }
    }
}
