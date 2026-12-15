package com.tengeer.springai.chatclientapi.controller;

import com.tengeer.springai.common.config.springdoc.ApiSort;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 复制对话客户端
 */
@ApiSort(9)
@Slf4j
@Tag(name = "Mutating the ChatClient", description = "复制 ChatClient")
@RestController
@RequestMapping("/api/mutatingTheChatClient")
public class MutatingTheChatClientController {

    private final ChatClient chatClient;

    public MutatingTheChatClientController(ChatClient.Builder builder) {
        chatClient = builder.build();
    }

    @ApiSort(1)
    @Operation(summary = "通过 ChatClient 复制", description = "用户消息：随便说点什么吧~")
    @GetMapping("/mutateByChatClient")
    public String mutateByChatClient(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        ChatClient.Builder mutatedBuilder = chatClient.mutate();
        ChatClient chatClient = mutatedBuilder.build();
        return chatClient.prompt()
                .user(userMessage)
                .call()
                .content();
    }

    @ApiSort(2)
    @Operation(summary = "通过 ChatClientRequestSpec 复制", description = "用户消息：随便说点什么吧~")
    @GetMapping("/mutateByChatClientRequestSpec")
    public String mutateByChatClientRequestSpec(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        ChatClient.ChatClientRequestSpec requestSpec = chatClient.prompt().user(userMessage);
        ChatClient.Builder mutatedBuilder = requestSpec.mutate();
        ChatClient chatClient = mutatedBuilder.build();
        return chatClient.prompt()
                .user(userMessage)
                .call()
                .content();
    }

}
