package edu.activity.model;

import java.time.LocalDateTime;

public class Notification {

    public int id;
    public String userId;
    public Integer activityId;
    public String activityTitle;
    public String type;
    public String category;
    public String title;
    public String content;
    public boolean alert;
    public boolean openCheckin;
    public LocalDateTime createdTime;
    public LocalDateTime deliveredTime;
}
