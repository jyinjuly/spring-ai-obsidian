package com.tengeer.springai.toolcalling.tools;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.context.i18n.LocaleContextHolder;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * [Tool Calling](obsidian://adv-uri?vault=spring-ai-obsidian&filepath=Reference%2FTool%20Calling%2FTool%20Calling.md&block=kzaabz)
 */
@Slf4j
public class DateTimeTools {

    @Tool(description = "获取用户所在时区中的当前日期和时间")
    String getCurrentDatetime() {
        return LocalDateTime.now().atZone(LocaleContextHolder.getTimeZone().toZoneId()).toString();
    }

    @Tool(description = "设置给定时间的用户告警，以ISO-8601格式提供")
    void setAlarm(String time) {
        LocalDateTime alarmTime = LocalDateTime.parse(time, DateTimeFormatter.ISO_DATE_TIME);
        log.warn("Alarm set for {}", alarmTime);
    }

}
