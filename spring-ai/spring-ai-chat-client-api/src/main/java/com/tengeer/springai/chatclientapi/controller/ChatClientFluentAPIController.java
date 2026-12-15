package com.tengeer.springai.chatclientapi.controller;

import com.tengeer.springai.common.config.springdoc.ApiSort;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 对话客户端流式 API
 */
@ApiSort(2)
@Slf4j
@Tag(name = "ChatClient Fluent API", description = "对话客户端流式 API")
@RestController
@RequestMapping("/api/chatClientFluentAPI")
public class ChatClientFluentAPIController {

    private final ChatClient chatClient;

    public ChatClientFluentAPIController(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    @ApiSort(1)
    @Operation(summary = "无参形式开启流式 API", description = "用户消息：随便说点什么吧~")
    @GetMapping("/startWithoutArguments")
    public String startWithoutArguments(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .user(userMessage)
                .call()
                .content();
    }

    @ApiSort(2)
    @Operation(summary = "Prompt 参数开启流式 API", description = "用户消息：随便说点什么吧~")
    @GetMapping("/startWithPrompt")
    public String startWithPrompt(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        Prompt prompt = new Prompt(new UserMessage(userMessage));

        return chatClient.prompt(prompt)
                .call()
                .content();
    }

    @ApiSort(3)
    @Operation(summary = "String 参数开启流式 API", description = "用户消息：随便说点什么吧~")
    @GetMapping("/startWithString")
    public String startWithString(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt(userMessage)
                .call()
                .content();
    }

}
