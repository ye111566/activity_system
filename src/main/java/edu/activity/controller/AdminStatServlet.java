package edu.activity.controller;

import edu.activity.model.Stat;
import edu.activity.model.User;
import edu.activity.service.ActivityService;
import edu.activity.util.Json;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

@WebServlet("/api/admin/stats")
public class AdminStatServlet extends ApiServlet {

    private final ActivityService activityService = new ActivityService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        User admin = adminUser(request, response);
        if (admin == null) {
            return;
        }
        try {
            List<Stat> list = activityService.stats();
            Json.write(response, 200, Json.ok("查询成功", Json.stats(list)));
        } catch (Exception e) {
            serverError(response, e);
        }
    }
}
