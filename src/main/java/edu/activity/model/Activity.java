package edu.activity.model;

import java.time.LocalDateTime;
import java.util.List;

public class Activity {

    public int id;
    public String title;
    public String category;
    public String location;
    public LocalDateTime startTime;
    public LocalDateTime endTime;
    public int capacity;
    public boolean needApply;
    public boolean startReminded;
    public String description;
    public String createBy;
    public LocalDateTime createTime;

    //以下字段是查询时带出来的
    public String teacherName;
    public int signupCount;
    public int presentCount;
    public String phase = "signup";
    public boolean signupOpen;
    public boolean checkinOpen;
    public boolean ended;
    public String myStatus = "none";
    public String myCheckinStatus;
    public LocalDateTime myCheckinTime;

    //学生端当前正在进行的签到
    public Integer activeSessionId;
    public LocalDateTime activeSessionEnd;
    public String activeSessionCode;

    //老师端最近一次发布的签到 活动结束也要能查看和改状态
    public Integer latestSessionId;
    public String latestSessionCode;
    public LocalDateTime latestSessionStart;
    public LocalDateTime latestSessionEnd;
    public boolean latestSessionActive;

    //学生活动详情里的参与人昵称
    public List<String> participants;

    public int remaining() {
        int left = capacity - signupCount;
        return left < 0 ? 0 : left;
    }
}
