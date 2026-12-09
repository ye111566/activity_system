package edu.activity.controller;

import edu.activity.model.Notification;
import edu.activity.model.User;
import edu.activity.service.NotificationService;
import edu.activity.util.Json;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

//学生页面轮询这个接口 离线期间没弹的alert在这里领走
@WebServlet("/api/notifications/pending")
public class PendingNotificationServlet extends ApiServlet {

    private final NotificationService notificationService = new NotificationService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        User user = studentUser(request, response);
        if (user == null) {
            return;
        }
        try {
            List<Notification> list = notificationService.claimPending(user.userId);
            Json.write(response, 200, Json.ok("查询成功", Json.notifications(list)));
        } catch (Exception e) {
            serverError(response, e);
        }
    }
}
