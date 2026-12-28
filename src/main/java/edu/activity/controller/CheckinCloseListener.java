package edu.activity.controller;

import edu.activity.service.CheckinCloseService;
import edu.activity.service.ReminderService;

import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.annotation.WebListener;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@WebListener
public class CheckinCloseListener implements ServletContextListener {

    private ScheduledExecutorService executor;

    @Override
    public void contextInitialized(ServletContextEvent event) {
        executor = Executors.newSingleThreadScheduledExecutor();
        executor.scheduleWithFixedDelay(new Runnable() {
            @Override
            public void run() {
                try {
                    new CheckinCloseService().closeExpired();
                } catch (Exception e) {
                    event.getServletContext().log("处理过期签到失败", e);
                }
                try {
                    new ReminderService().sendDueReminders();
                } catch (Exception e) {
                    event.getServletContext().log("发送活动提醒失败", e);
                }
            }
        }, 0, 10, TimeUnit.SECONDS);
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        if (executor != null) {
            executor.shutdownNow();
        }
    }
}
