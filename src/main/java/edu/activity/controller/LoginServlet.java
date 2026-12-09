package edu.activity.controller;

import edu.activity.model.User;
import edu.activity.service.ServiceException;
import edu.activity.service.UserService;
import edu.activity.util.Json;
import edu.activity.util.Params;
import edu.activity.util.Sessions;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

@WebServlet("/api/login")
public class LoginServlet extends ApiServlet {

    private final UserService userService = new UserService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        request.setCharacterEncoding("UTF-8");
        HttpSession oldSession = request.getSession(false);
        if (oldSession != null) {
            oldSession.invalidate();
        }
        try {
            User user = userService.login(Params.get(request, "username"),
                    Params.get(request, "password"));

            HttpSession session = request.getSession(true);
            session.setMaxInactiveInterval(1800);
            session.setAttribute(Sessions.LOGIN_USER, user);

            Json.write(response, 200, Json.ok("登录成功", Json.user(user)));
        } catch (ServiceException e) {
            fail(response, e);
        } catch (Exception e) {
            serverError(response, e);
        }
    }
}
