package edu.activity.controller;

import edu.activity.model.User;
import edu.activity.util.Json;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet("/api/me")
public class MeServlet extends ApiServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        User user = loginUser(request, response);
        if (user == null) {
            return;
        }
        Json.write(response, 200, Json.ok("查询成功", Json.user(user)));
    }
}
