package edu.activity.model;

import java.time.LocalDateTime;

public class Signup {

    public int id;
    public int activityId;
    public String username;
    public LocalDateTime signTime;
    public String status;
    public String checkinStatus;
    public LocalDateTime checkinTime;
    public String checkinType;

    //联表查出来的活动信息
    public String activityTitle;
    public String category;
    public String location;
    public LocalDateTime startTime;
    public LocalDateTime endTime;

    //管理员或老师看名单时带出的姓名
    public String realName;

    //学生看自己的报名时带出的签到信息
    public Integer activeSessionId;
    public LocalDateTime activeSessionEnd;
}
