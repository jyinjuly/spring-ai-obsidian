package com.tengeer.springai.chatclientapi.controller;

import com.tengeer.springai.common.config.springdoc.ApiSort;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

/**
 * stream() 调用返回值
 */
@ApiSort(6)
@Slf4j
@Tag(name = "stream() return values", description = "stream() 调用返回值")
@RestController
@RequestMapping("/api/streamReturnValues")
public class StreamReturnValuesController {

    private final ChatClient chatClient;

    public StreamReturnValuesController(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    @ApiSort(1)
    @Operation(summary = "返回字符串", description = "用户消息：随便说点什么吧~")
    @GetMapping(value = "/string", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> string(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .user(userMessage)
                .stream().content();
    }

    @ApiSort(2)
    @Operation(summary = "返回 ChatResponse", description = "用户消息：随便说点什么吧~")
    @GetMapping(value = "/chatResponse", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ChatResponse> chatResponse(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .user(userMessage)
                .stream()
                .chatResponse();
    }

    @ApiSort(3)
    @Operation(summary = "返回 ChatClientResponse", description = "用户消息：随便说点什么吧~")
    @GetMapping(value = "/chatClientResponse", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ChatClientResponse> chatClientResponse(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .user(userMessage)
                .stream()
                .chatClientResponse();
    }

}
