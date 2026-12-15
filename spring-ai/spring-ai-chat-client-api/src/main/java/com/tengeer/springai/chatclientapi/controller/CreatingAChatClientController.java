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
 * 创建对话客户端
 */
@ApiSort(1)
@Slf4j
@Tag(name = "Creating a ChatClient", description = "创建对话客户端")
@RestController
@RequestMapping("/api/creatingAChatClient")
public class CreatingAChatClientController {

    @Autowired
    private ChatClient defaultChatClient;

    @Autowired
    private ChatClient customChatClient;

    @Autowired
    private ChatClient deepseekChatClient;

    @Autowired
    private ChatClient minimaxChatClient;

    @Autowired
    private ChatClient kimiChatClient;

    @Autowired
    private ChatClient glmChatClient;

    private final ChatClient chatClient;

    /**
     * 构造器注入：ChatClient.Builder Bean 由 {@link org.springframework.ai.model.chat.client.autoconfigure.ChatClientAutoConfiguration} 生产
     */
    public CreatingAChatClientController(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    @ApiSort(1)
    @Operation(summary = "使用自动配置的 ChatClient.Builder", description = "用户消息：随便说点什么吧~")
    @GetMapping("/useAutoconfiguredChatClientBuilder")
    public String useAutoconfiguredChatClientBuilder(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .user(userMessage)
                .call()
                .content();
    }

    @ApiSort(2)
    @Operation(summary = "具有单一模型类型的多个对话客户端", description = "用户消息：随便说点什么吧~")
    @GetMapping("/multiChatClientsBySingleModelType")
    public String multiChatClientsBySingleModelType(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        String content1 = defaultChatClient.prompt()
                .user(userMessage)
                .call()
                .content();

        String content2 = customChatClient.prompt()
                .user(userMessage)
                .call()
                .content();

        return "【Default Chat Client】\n\n" + content1 + "\n\n【Custom Chat Client】\n\n" + content2;
    }

    @ApiSort(3)
    @Operation(summary = "适用于不同模型类型的对话客户端", description = "用户消息：随便说点什么吧~")
    @GetMapping("/multiChatClientsByMultiModelTypes")
    public String multiChatClientsByMultiModelTypes(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        String content1 = deepseekChatClient.prompt()
                .user(userMessage)
                .call()
                .content();

        String content2 = minimaxChatClient.prompt()
                .user(userMessage)
                .call()
                .content();

        return "【DeepSeek Chat Client】\n\n" + content1 + "\n\n【MiniMax Chat Client】\n\n" + content2;
    }

    @ApiSort(4)
    @Operation(summary = "多个与 OpenAI 兼容的 API 端点", description = "用户消息：随便说点什么吧~")
    @GetMapping("/multiChatClientsByMultiOpenAIEndpoints")
    public String multiChatClientsByMultiOpenAIEndpoints(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        String content1 = kimiChatClient.prompt()
                .user(userMessage)
                .call()
                .content();

        String content2 = glmChatClient.prompt()
                .user(userMessage)
                .call()
                .content();

        return "【Kimi Chat Client】\n\n" + content1 + "\n\n【GLM Chat Client】\n\n" + content2;
    }

}
