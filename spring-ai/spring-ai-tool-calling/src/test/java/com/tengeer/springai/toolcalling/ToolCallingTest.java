package com.tengeer.springai.toolcalling;

import com.tengeer.springai.toolcalling.tools.DateTimeTools;
import com.tengeer.springai.toolcalling.tools.WeatherTools;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.method.MethodToolCallback;
import org.springframework.ai.tool.support.ToolDefinitions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.util.ReflectionUtils;
import org.springframework.web.client.RestTemplate;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Slf4j
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class ToolCallingTest {

    @LocalServerPort
    private int port;

    @Autowired
    private ToolCallback getWeather;

    @Autowired
    private SyncMcpToolCallbackProvider mcpTools;

    private final ChatClient chatClient;

    @Autowired
    public ToolCallingTest(ChatClient.Builder builder, SessionService sessionService) {
        chatClient = builder
                .defaultAdvisors(SessionAdvisors
                        .builder(sessionService).sessionIdInToolContext(true)
                        .build())
                .build();
    }

    /**
     * [Tool Calling](obsidian://adv-uri?vault=spring-ai-obsidian&filepath=Reference%2FTool%20Calling%2FTool%20Calling.md&block=926psk)
     */
    @Test
    void setAlarm() {
        String sessionId = UUID.randomUUID().toString();

        String response = this.chatClient
                .prompt("你能设置一个从现在起10分钟后的告警吗？")
                .advisors(SessionAdvisors.session(sessionId))
                .tools(new DateTimeTools())
                .call()
                .content();

        log.info(response);
    }

    /**
     * [Tool Calling](obsidian://adv-uri?vault=spring-ai-obsidian&filepath=Reference%2FTool%20Calling%2FTool%20Calling.md&block=3p8ow0)
     */
    @Test
    void methodToolCallback() {
        Method method = ReflectionUtils.findMethod(WeatherTools.class, "getWeather", String.class, String.class);
        MethodToolCallback toolCallback = MethodToolCallback.builder()
                .toolDefinition(ToolDefinitions.builder(method)
                        .description("获取某个城市在特定时间的天气")
                        .build())
                .toolMethod(method)
                .toolObject(new WeatherTools())
                .build();

        String sessionId = UUID.randomUUID().toString();

        String response = this.chatClient
                .prompt("你可以帮我查询一下北京今天的天气吗？")
                .advisors(SessionAdvisors.session(sessionId))
                .tools(toolCallback)
                .call()
                .content();

        log.info(response);
    }

    /**
     * [Tool Calling](obsidian://adv-uri?vault=spring-ai-obsidian&filepath=Reference%2FTool%20Calling%2FTool%20Calling.md&block=1zu0ci)
     * {@link com.tengeer.springai.toolcalling.config.WeatherToolsConfig}
     */
    @Test
    void toolCallbackBean() {
        String sessionId = UUID.randomUUID().toString();

        String response = this.chatClient
                .prompt("你可以帮我查询一下北京今天的天气吗？")
                .advisors(SessionAdvisors.session(sessionId))
                .tools(getWeather)
                .call()
                .content();

        log.info(response);
    }

    /**
     * [Tool Calling](obsidian://adv-uri?vault=spring-ai-obsidian&filepath=Reference%2FTool%20Calling%2FTool%20Calling.md&block=hx09cb)
     */
    @Test
    void mcpTools() {
        String sessionId = UUID.randomUUID().toString();

        String response = this.chatClient
                .prompt("你可以帮我查询一下北京今天的天气吗？")
                .advisors(SessionAdvisors.session(sessionId))
                .tools(mcpTools)
                .call()
                .content();

        log.info(response);
    }

    /**
     * [Tool Calling](obsidian://adv-uri?vault=spring-ai-obsidian&filepath=Reference%2FTool%20Calling%2FTool%20Calling.md&block=b518sb)
     * {@link com.tengeer.springai.toolcalling.mcp.McpDateTimeTools}
     */
    @Test
    void localMcpServer() {
        RestTemplate restTemplate = new RestTemplate();

        // 关键：替换默认的 StringHttpMessageConverter，使用 UTF-8 解码响应，解决中文乱码
        restTemplate.getMessageConverters().removeIf(StringHttpMessageConverter.class::isInstance);
        restTemplate.getMessageConverters().addFirst(new StringHttpMessageConverter(StandardCharsets.UTF_8));

        String url = "http://localhost:" + port + "/mcp";

        // ========== 1. initialize，获取 Session ID ==========
        HttpHeaders initHeaders = new HttpHeaders();
        initHeaders.setContentType(MediaType.APPLICATION_JSON);
        initHeaders.setAccept(List.of(MediaType.APPLICATION_JSON, MediaType.TEXT_EVENT_STREAM));

        String initBody = """
                {
                  "jsonrpc": "2.0",
                  "id": 1,
                  "method": "initialize",
                  "params": {
                    "protocolVersion": "2025-03-26",
                    "capabilities": {},
                    "clientInfo": { "name": "resttemplate-test", "version": "1.0" }
                  }
                }
                """;

        ResponseEntity<String> initResp = restTemplate.exchange(url, HttpMethod.POST, new HttpEntity<>(initBody, initHeaders), String.class);

        assertThat(initResp.getStatusCode().is2xxSuccessful()).isTrue();
        String sessionId = initResp.getHeaders().getFirst("Mcp-Session-Id");
        assertThat(sessionId).as("initialize 必须返回 Mcp-Session-Id").isNotBlank();
        log.info("Session ID = {}", sessionId);

        // ========== 2. tools/list ==========
        HttpHeaders listHeaders = new HttpHeaders();
        listHeaders.setContentType(MediaType.APPLICATION_JSON);
        listHeaders.setAccept(List.of(MediaType.APPLICATION_JSON, MediaType.TEXT_EVENT_STREAM));
        listHeaders.set("Mcp-Session-Id", sessionId);

        String listBody = """
                {"jsonrpc":"2.0","id":2,"method":"tools/list","params":{}}
               """;

        ResponseEntity<String> listResp = restTemplate.exchange(url, HttpMethod.POST, new HttpEntity<>(listBody, listHeaders), String.class);

        assertThat(listResp.getStatusCode().is2xxSuccessful()).isTrue();
        String listResult = listResp.getBody();
        log.info("tools/list = {}", listResult);
        assertThat(listResult).contains("getCurrentDatetime").contains("setAlarm");

        // ========== 3. tools/call（调用 getWeather） ==========
        HttpHeaders callHeaders = new HttpHeaders();
        callHeaders.setContentType(MediaType.APPLICATION_JSON);
        callHeaders.setAccept(List.of(MediaType.APPLICATION_JSON, MediaType.TEXT_EVENT_STREAM));
        callHeaders.set("Mcp-Session-Id", sessionId);

        String callBody = """
                {
                  "jsonrpc": "2.0",
                  "id": 3,
                  "method": "tools/call",
                  "params": {
                    "name": "setAlarm",
                    "arguments": {
                      "arg0": "2026-12-17T18:34:04+08:00"
                    }
                  }
                }
                """;

        ResponseEntity<String> callResp = restTemplate.exchange(url, HttpMethod.POST, new HttpEntity<>(callBody, callHeaders), String.class);

        assertThat(callResp.getStatusCode().is2xxSuccessful()).isTrue();
        String callResult = callResp.getBody();
        log.info("tools/call = {}", callResult);
        assertThat(callResult).contains("Done");
    }

}
