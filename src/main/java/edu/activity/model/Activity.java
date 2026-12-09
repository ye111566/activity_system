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
    public String signCode;
    public String description;
    public String status;
    public String createBy;
    public LocalDateTime createTime;

    //以下字段是查询时算出来的
    public int signupCount;
    public boolean signupOpen;
    public boolean checkinOpen;
    public boolean ended;
    public String myStatus = "none";
    public LocalDateTime myCheckinTime;

    public int remaining() {
        int left = capacity - signupCount;
        return left < 0 ? 0 : left;
    }

    public boolean cancelled() {
        return "cancelled".equals(status);
    }
}
