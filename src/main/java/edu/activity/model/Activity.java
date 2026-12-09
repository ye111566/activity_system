package edu.activity.model;

import java.time.LocalDateTime;

public class Activity {

    public int id;
    public String title;
    public String category;
    public String location;
    public LocalDateTime startTime;
    public LocalDateTime endTime;
    public LocalDateTime signStart;
    public LocalDateTime signEnd;
    public int capacity;
    public String description;
    public String createBy;
    public LocalDateTime createTime;

    //以下字段是查询时带出来的
    public String teacherName;
    public int signupCount;
    public int presentCount;
    public boolean signupOpen;
    public boolean checkinOpen;
    public boolean ended;
    public String myStatus = "none";
    public String myCheckinStatus;
    public LocalDateTime myCheckinTime;

    //当前正在进行的签到 没有就是null
    public Integer activeSessionId;
    public LocalDateTime activeSessionEnd;
    public String activeSessionCode;

    public int remaining() {
        int left = capacity - signupCount;
        return left < 0 ? 0 : left;
    }
}
