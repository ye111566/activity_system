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
import java.util.List;

//老师编辑名单时查可以加进来的学生
@WebServlet("/api/teacher/students")
public class TeacherStudentServlet extends ApiServlet {

    private final SignupService signupService = new SignupService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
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
            List<User> list = signupService.addableStudents(teacher, activityId);
            Json.write(response, 200, Json.ok("查询成功", Json.users(list)));
        } catch (ServiceException e) {
            fail(response, e);
        } catch (Exception e) {
            serverError(response, e);
        }
    }
}
