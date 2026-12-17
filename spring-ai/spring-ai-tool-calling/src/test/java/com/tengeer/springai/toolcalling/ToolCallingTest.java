package com.tengeer.springai.toolcalling;

import com.tengeer.springai.toolcalling.tools.DateTimeTools;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.UUID;

@Slf4j
@SpringBootTest
public class ToolCallingTest {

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

}
