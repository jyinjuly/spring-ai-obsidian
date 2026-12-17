package com.tengeer.springai.toolcalling.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

/**
 * [Tool Calling](obsidian://adv-uri?vault=spring-ai-obsidian&filepath=Reference%2FTool%20Calling%2FTool%20Calling.md&block=rcx6kb)
 */
public class WeatherTools {

    @Tool(description = "获取某个城市在特定时间的天气")
    public String getWeather(@ToolParam(description = "城市名称") String city,
                             @ToolParam(description = "ISO-8601格式的时间", required = false) String at) {
        String weather;
//        weather = weatherService.fetch(city, at); // 模拟调用天气服务
        weather = "北京今天（2026-12-31）的天气晴朗！";
        return weather;
    }

}
