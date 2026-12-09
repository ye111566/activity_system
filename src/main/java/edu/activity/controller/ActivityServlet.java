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

@WebServlet("/api/activities")
public class ActivityServlet extends ApiServlet {

    private final ActivityService activityService = new ActivityService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        User user = loginUser(request, response);
        if (user == null) {
            return;
        }
        try {
            int id = Params.getInt(request, "id");
            if (id > 0) {
                Activity activity = activityService.detail(id, user);
                Json.write(response, 200, Json.ok("查询成功", Json.activity(activity, false)));
                return;
            }
            String keyword = Params.get(request, "keyword");
            List<Activity> list = activityService.list(keyword, "published", user);
            Json.write(response, 200, Json.ok("查询成功", Json.activities(list, false)));
        } catch (ServiceException e) {
            fail(response, e);
        } catch (Exception e) {
            serverError(response, e);
        }
    }
}
