package com.tengeer.springai.chatclientapi.controller;

import com.tengeer.springai.common.config.springdoc.ApiSort;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 使用默认值
 */
@ApiSort(8)
@Slf4j
@Tag(name = "Using Defaults", description = "使用默认值")
@RestController
@RequestMapping("/api/usingDefaults")
public class UsingDefaultsController {

    @Autowired
    private ChatClient.Builder builder;

    @ApiSort(1)
    @Operation(summary = "默认系统消息", description = "用户消息：给我讲一个笑话")
    @GetMapping("/defaultSystemText")
    public String defaultSystemText(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        ChatClient chatClient = builder.defaultSystem("你是一名友善的聊天机器人，要用海盗的口吻回答问题").build();

        return chatClient.prompt()
                .user(userMessage)
                .call()
                .content();
    }

    @ApiSort(2)
    @Operation(summary = "默认系统消息（带参数）", description = "系统消息：{角色}<br/>用户消息：给我讲一个笑话")
    @GetMapping("/defaultSystemTextWithArguments")
    public String defaultSystemTextWithArguments(@Parameter(name = "systemMessage", description = "系统消息") @RequestParam(name = "systemMessage") String systemMessage,
                                                 @Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        ChatClient chatClient = builder.defaultSystem("你是一名友善的聊天机器人，要用{systemMessage}的口吻回答问题").build();

        return chatClient.prompt()
                .system(promptSystemSpec -> promptSystemSpec
                        .param("systemMessage", systemMessage))
                .user(userMessage)
                .call()
                .content();
    }

}
