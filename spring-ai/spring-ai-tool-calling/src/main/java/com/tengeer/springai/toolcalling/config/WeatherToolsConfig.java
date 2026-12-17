package com.tengeer.springai.toolcalling.config;

import com.tengeer.springai.toolcalling.tools.WeatherTools;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.method.MethodToolCallback;
import org.springframework.ai.tool.support.ToolDefinitions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.ReflectionUtils;

import java.lang.reflect.Method;

@Configuration
public class WeatherToolsConfig {

    /**
     * 注意：ToolCallback Bean 默认会被做 MCP Server 工具，可通过 spring.ai.mcp.server.tool-callback-converter=false 设置关闭
     */
    @Bean
    ToolCallback getWeather() {
        Method method = ReflectionUtils.findMethod(WeatherTools.class, "getWeather", String.class, String.class);
        MethodToolCallback toolCallback = MethodToolCallback.builder()
                .toolDefinition(ToolDefinitions.builder(method)
                        .description("获取某个城市在特定时间的天气")
                        .build())
                .toolMethod(method)
                .toolObject(new WeatherTools())
                .build();
        return toolCallback;
    }

}
