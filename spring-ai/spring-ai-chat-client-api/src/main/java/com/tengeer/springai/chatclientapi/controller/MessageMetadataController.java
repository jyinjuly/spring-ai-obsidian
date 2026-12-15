package com.tengeer.springai.chatclientapi.controller;

import com.alibaba.fastjson.JSONObject;
import com.tengeer.springai.common.config.springdoc.ApiSort;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 消息元数据
 */
@ApiSort(7)
@Slf4j
@Tag(name = "Message Metadata", description = "消息元数据")
@RestController
@RequestMapping("/api/messageMetadata")
public class MessageMetadataController {

    @Autowired
    private ChatClient.Builder builder;

    private final ChatClient chatClient;

    public MessageMetadataController(ChatClient.Builder builder) {
        chatClient = builder.build();
    }

    @ApiSort(1)
    @Operation(summary = "向用户消息添加元数据", description = "用户消息：随便说点什么吧~")
    @GetMapping("/addMetadata2UserMessage")
    public String addMetadata2UserMessage(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        // 批量添加元数据
        Map<String, Object> userMetadata = Map.of(
                "userId", "user-456",
                "messageId", "msg-123"
        );

        return chatClient.prompt()
                .user(promptUserSpec -> promptUserSpec.text(userMessage)
                        .metadata(userMetadata)
                        .metadata("priority", "high"))
                .call()
                .content();
    }

    @ApiSort(2)
    @Operation(summary = "向系统消息添加元数据", description = "系统消息：你是一个笑话大师~")
    @GetMapping("/addMetadata2SystemMessage")
    public String addMetadata2SystemMessage(@Parameter(name = "systemMessage", description = "系统消息") @RequestParam(name = "systemMessage") String systemMessage) {
        // 批量添加元数据
        Map<String, Object> systemMetadata = Map.of(
                "version", "1.0",
                "model", "gpt-4"
        );

        return chatClient.prompt()
                .system(promptSystemSpec -> promptSystemSpec
                        .text(systemMessage)
                        .metadata(systemMetadata))
                .user("给我讲一个笑话")
                .call()
                .content();
    }

    @ApiSort(3)
    @Operation(summary = "默认的元数据支持", description = "系统消息：你是一个笑话大师~<br/>用户消息：给我讲一个笑话吧~")
    @GetMapping("/defaultMetadataSupport")
    public String defaultMetadataSupport(@Parameter(name = "systemMessage", description = "系统消息") @RequestParam(name = "systemMessage") String systemMessage,
                                         @Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        ChatClient chatClient = builder
                .defaultSystem(promptSystemSpec -> promptSystemSpec
                        .metadata("defaultSystemK1", "defaultSystemV1")
                        .metadata("defaultSystemK2", "defaultSystemV2"))
                .defaultUser(promptUserSpec -> promptUserSpec
                        .metadata("defaultUserK1", "defaultUserV1")
                        .metadata("defaultUserK2", "defaultUserV2"))
                .build();

        return chatClient.prompt()
                .system(systemMessage)
                .user(userMessage)
                .call()
                .content();
    }

    /**
     * 1. metadata key cannot be null or empty
     * 2. metadata value cannot be null
     */
    @ApiSort(4)
    @Operation(summary = "元数据校验", description = "用户消息：随便说点什么吧~")
    @GetMapping("/metadataValidation")
    public String metadataValidation(@Parameter(name = "userMessage", description = "系统消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .user(promptUserSpec -> promptUserSpec.text(userMessage)
                        .metadata(null, "v1")
                        .metadata("", "v2")
                        .metadata("k3", null))
                .call()
                .content();
    }

    @ApiSort(5)
    @Operation(summary = "访问元数据", description = "系统消息：你是一个笑话大师~<br/>用户消息：给我讲一个笑话吧~")
    @GetMapping("/accessingMetadata")
    public String accessingMetadata(@Parameter(name = "systemMessage", description = "系统消息") @RequestParam(name = "systemMessage") String systemMessage,
                                    @Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        ChatClient chatClient = builder
                .defaultAdvisors(new CustomCallAdvisor())
                .build();

        return chatClient.prompt()
                .system(promptSystemSpec -> promptSystemSpec
                        .text(systemMessage)
                        .metadata("systemMetadataKey", "systemMetadataValue"))
                .user(promptUserSpec -> promptUserSpec
                        .text(userMessage)
                        .metadata("userMetadataKey", "userMetadataValue"))
                .call()
                .content();
    }

    static class CustomCallAdvisor implements CallAdvisor {

        @Override
        public ChatClientResponse adviseCall(ChatClientRequest chatClientRequest, CallAdvisorChain callAdvisorChain) {
            Prompt prompt = chatClientRequest.prompt();
            for (Message message : prompt.getInstructions()) {
                Map<String, Object> metadata = message.getMetadata();
                log.info("{} message metadata：{}", message.getMessageType().getValue(), JSONObject.toJSONString(metadata));
            }


            return callAdvisorChain.nextCall(chatClientRequest);
        }

        @Override
        public String getName() {
            return "CustomCallAdvisor";
        }

        @Override
        public int getOrder() {
            return 0;
        }
    }

}
