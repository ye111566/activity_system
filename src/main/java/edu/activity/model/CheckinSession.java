package edu.activity.model;

import java.time.LocalDateTime;

public class CheckinSession {

    public int id;
    public int activityId;
    public String code;
    public LocalDateTime startTime;
    public LocalDateTime endTime;
    public String createBy;
    public LocalDateTime createTime;
    public boolean closed;
    public boolean endReminded;

    //查学生通知时带出的活动名称
    public String activityTitle;
}
