package edu.activity.controller;

import edu.activity.model.CheckinSession;
import edu.activity.model.User;
import edu.activity.service.CheckinService;
import edu.activity.service.ServiceException;
import edu.activity.util.Json;
import edu.activity.util.Params;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet("/api/teacher/checkin")
public class TeacherCheckinServlet extends ApiServlet {

    private final CheckinService checkinService = new CheckinService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        request.setCharacterEncoding("UTF-8");
        User teacher = teacherUser(request, response);
        if (teacher == null) {
            return;
        }
        int activityId = Params.getInt(request, "activityId");
        if (activityId <= 0) {
            Json.write(response, 400, Json.fail("INVALID_PARAMETER", "活动参数不正确"));
            return;
        }
        try {
            CheckinSession session = checkinService.publish(teacher, activityId,
                    Params.get(request, "mode"), Params.get(request, "code"),
                    Params.getInt(request, "minutes"));
            Json.write(response, 200, Json.ok("签到已发布", Json.session(session)));
        } catch (ServiceException e) {
            fail(response, e);
        } catch (Exception e) {
            serverError(response, e);
        }
    }
}
