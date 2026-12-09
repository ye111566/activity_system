package edu.activity.controller;

import edu.activity.model.CheckinSession;
import edu.activity.model.User;
import edu.activity.service.CheckinService;
import edu.activity.util.Json;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

@WebServlet("/api/alerts")
public class AlertServlet extends ApiServlet {

    private final CheckinService checkinService = new CheckinService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        User user = studentUser(request, response);
        if (user == null) {
            return;
        }
        try {
            List<CheckinSession> list = checkinService.alerts(user.username);
            Json.write(response, 200, Json.ok("查询成功", Json.alerts(list)));
        } catch (Exception e) {
            serverError(response, e);
        }
    }
}
