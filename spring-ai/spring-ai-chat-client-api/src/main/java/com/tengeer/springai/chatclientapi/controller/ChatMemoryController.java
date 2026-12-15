package com.tengeer.springai.chatclientapi.controller;

import com.alibaba.fastjson.JSONObject;
import com.tengeer.springai.common.config.springdoc.ApiSort;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 对话记忆
 */
@ApiSort(11)
@Slf4j
@Tag(name = "Chat Memory", description = "对话记忆")
@RestController
@RequestMapping("/api/chatMemory")
public class ChatMemoryController {

    private static final String CONVERSATION_ID = "550e8400-e29b-41d4-a716-446655440089";

    private final ChatClient chatClient;
    private final ChatMemory chatMemory;

    public ChatMemoryController(ChatClient.Builder builder, ChatMemory chatMemory) {
        chatClient = builder.build();
        this.chatMemory = chatMemory;
    }

    @ApiSort(1)
    @Operation(summary = "访问历史对话", description = "随便说点什么吧~")
    @GetMapping("/accessConversationHistory")
    public String accessConversationHistory(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        chatClient.prompt()
                .advisors(advisorSpec -> advisorSpec
                        .advisors(
                                MessageChatMemoryAdvisor.builder(chatMemory).build()
                        ).param(ChatMemory.CONVERSATION_ID, CONVERSATION_ID))
                .user(userMessage)
                .call()
                .content();

        List<Message> messages = this.chatMemory.get(CONVERSATION_ID);
        return JSONObject.toJSONString(messages);
    }

    @ApiSort(2)
    @Operation(summary = "清除历史对话")
    @GetMapping("/clearConversationHistory")
    public String clearConversationHistory() {
        this.chatMemory.clear(CONVERSATION_ID);
        List<Message> messages = this.chatMemory.get(CONVERSATION_ID);
        return JSONObject.toJSONString(messages);
    }

}
