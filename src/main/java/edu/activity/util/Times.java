package edu.activity.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

public final class Times {

    private Times() {
    }

    //前端datetime-local传过来的是2026-12-10T19:00这种格式
    public static LocalDateTime parse(String text) {
        try {
            return LocalDateTime.parse(text.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("时间格式不正确");
        }
    }
}
