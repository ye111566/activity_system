package edu.activity.controller;

import edu.activity.model.Signup;
import edu.activity.model.User;
import edu.activity.service.CheckinService;
import edu.activity.service.ServiceException;
import edu.activity.service.SignupService;
import edu.activity.util.Json;
import edu.activity.util.Params;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

@WebServlet("/api/teacher/signups")
public class TeacherSignupServlet extends ApiServlet {

    private final SignupService signupService = new SignupService();
    private final CheckinService checkinService = new CheckinService();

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
            List<Signup> list = checkinService.attendees(teacher, activityId);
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
        User teacher = teacherUser(request, response);
        if (teacher == null) {
            return;
        }
        int activityId = Params.getInt(request, "activityId");
        String userId = Params.get(request, "userId");
        if (activityId <= 0 || userId.isEmpty()) {
            Json.write(response, 400, Json.fail("INVALID_PARAMETER", "参数不完整"));
            return;
        }
        try {
            String action = Params.get(request, "action");
            if ("approve".equals(action)) {
                signupService.approve(teacher, activityId, userId);
                Json.write(response, 200, Json.ok("已通过申请"));
            } else if ("reject".equals(action)) {
                signupService.reject(teacher, activityId, userId);
                Json.write(response, 200, Json.ok("已拒绝申请"));
            } else if ("remove".equals(action)) {
                signupService.teacherRemove(teacher, activityId, userId);
                Json.write(response, 200, Json.ok("已移出名单"));
            } else if ("add".equals(action)) {
                signupService.teacherAdd(teacher, activityId, userId);
                Json.write(response, 200, Json.ok("已加入名单"));
            } else if ("attendance".equals(action)) {
                checkinService.teacherSetStatus(teacher, activityId, userId,
                        Params.get(request, "status"));
                Json.write(response, 200, Json.ok("签到状态已修改"));
            } else {
                throw new ServiceException("INVALID_PARAMETER", "操作类型不正确");
            }
        } catch (ServiceException e) {
            fail(response, e);
        } catch (Exception e) {
            serverError(response, e);
        }
    }
}
