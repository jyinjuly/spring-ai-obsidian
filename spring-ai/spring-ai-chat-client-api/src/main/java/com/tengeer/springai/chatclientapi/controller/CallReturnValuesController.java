package com.tengeer.springai.chatclientapi.controller;

import com.tengeer.springai.common.config.springdoc.ApiSort;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.ResponseEntity;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * call() 调用返回值
 */
@ApiSort(5)
@Slf4j
@Tag(name = "call() return values", description = "call() 调用返回值")
@RestController
@RequestMapping("/api/callReturnValues")
public class CallReturnValuesController {

    private final ChatClient chatClient;

    public CallReturnValuesController(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    @ApiSort(1)
    @Operation(summary = "返回字符串", description = "用户消息：随便说点什么吧~")
    @GetMapping("/string")
    public String string(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .user(userMessage)
                .call()
                .content();
    }

    @ApiSort(2)
    @Operation(summary = "返回 ChatResponse", description = "用户消息：随便说点什么吧~")
    @GetMapping("/chatResponse")
    public ChatResponse chatResponse(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .user(userMessage)
                .call()
                .chatResponse();
    }

    @ApiSort(3)
    @Operation(summary = "返回 ChatClientResponse", description = "用户消息：随便说点什么吧~")
    @GetMapping("/chatClientResponse")
    public ChatClientResponse chatClientResponse(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .user(userMessage)
                .call()
                .chatClientResponse();
    }

    @ApiSort(4)
    @Operation(summary = "返回实体", description = "用户消息：帮我生成一份xxx的影视作品清单")
    @GetMapping("/entity")
    public ChatClientResponsesController.ActorFilms entity(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .user(userMessage)
                .call()
                .entity(ChatClientResponsesController.ActorFilms.class);
    }

    /**
     * Java 泛型擦除，`List.class`只能告诉框架返回 List，没法告知集合内元素是`ActorFilms`，序列化会丢失元素类型，解析失败。
     * 所以 Spring AI 提供重载方法：`entity(ParameterizedTypeReference<T> type)`。
     */
    @ApiSort(5)
    @Operation(summary = "返回实体（带泛型）", description = "用户消息：帮我生成一份xxx和yyy的影视作品清单")
    @GetMapping("/entityWithGenerics")
    public List<ChatClientResponsesController.ActorFilms> entityWithGenerics(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .user(userMessage)
                .call()
                .entity(new ParameterizedTypeReference<>() {});
    }

    @ApiSort(6)
    @Operation(summary = "返回实体（自定义转换器）", description = "用户消息：帮我生成一份xxx的影视作品清单")
    @GetMapping("/entityByCustomConverter")
    public ChatClientResponsesController.ActorFilms entityByCustomConverter(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .user(userMessage)
                .call()
                .entity(new ChatClientResponsesController.CustomOutputConverter());
    }

    /**
     * 1. useProviderStructuredOutput()：第一层保障，交给大模型厂商原生能力，请求阶段就传递 JSON Schema，让模型底层强制输出合规 JSON，从源头降低格式错误概率；
     * 2. validateSchema()：第二层兜底校验重试；即便原生结构化输出偶尔出现异常，框架仍会校验、携带报错信息重试请求，双重提升结构化解析成功率。
     */
    @ApiSort(7)
    @Operation(summary = "返回实体（提供商原生结构化输出）", description = "用户消息：帮我生成一份xxx的影视作品清单")
    @GetMapping("/entityByProviderNative")
    public ChatClientResponsesController.ActorFilms entityByProviderNative(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .user(userMessage)
                .call()
                .entity(ChatClientResponsesController.ActorFilms.class, entityParamSpec -> entityParamSpec
                        .useProviderStructuredOutput()
                        .validateSchema());
    }

    @ApiSort(8)
    @Operation(summary = "返回实体（带泛型）（提供商原生结构化输出）", description = "用户消息：帮我生成一份xxx和yyy的影视作品清单")
    @GetMapping("/entityWithGenericsByProviderNative")
    public List<ChatClientResponsesController.ActorFilms> entityWithGenericsByProviderNative(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .user(userMessage)
                .call()
                .entity(new ParameterizedTypeReference<>() {}, entityParamSpec -> entityParamSpec
                        .useProviderStructuredOutput()
                        .validateSchema());
    }

    @ApiSort(9)
    @Operation(summary = "返回实体（自定义转换器）（提供商原生结构化输出）", description = "用户消息：帮我生成一份xxx的影视作品清单")
    @GetMapping("/entityByCustomConverterAndProviderNative")
    public ChatClientResponsesController.ActorFilms entityByCustomConverterAndProviderNative(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .user(userMessage)
                .call()
                .entity(new ChatClientResponsesController.CustomOutputConverter(), entityParamSpec -> entityParamSpec
                        .useProviderStructuredOutput()
                        .validateSchema());
    }

    @ApiSort(10)
    @Operation(summary = "返回 ResponseEntity", description = "用户消息：帮我生成一份xxx的影视作品清单")
    @GetMapping("/responseEntity")
    public ResponseEntity<ChatResponse, ChatClientResponsesController.ActorFilms> responseEntity(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .user(userMessage)
                .call()
                .responseEntity(ChatClientResponsesController.ActorFilms.class);
    }

    /**
     * Java 泛型擦除，`List.class`只能告诉框架返回 List，没法告知集合内元素是`ActorFilms`，序列化会丢失元素类型，解析失败。
     * 所以 Spring AI 提供重载方法：`entity(ParameterizedTypeReference<T> type)`。
     */
    @ApiSort(11)
    @Operation(summary = "返回 ResponseEntity（带泛型）", description = "用户消息：帮我生成一份xxx和yyy的影视作品清单")
    @GetMapping("/responseEntityWithGenerics")
    public ResponseEntity<ChatResponse, List<ChatClientResponsesController.ActorFilms>> responseEntityWithGenerics(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .user(userMessage)
                .call()
                .responseEntity(new ParameterizedTypeReference<>() {});
    }

    @ApiSort(12)
    @Operation(summary = "返回 ResponseEntity（自定义转换器）", description = "用户消息：帮我生成一份xxx的影视作品清单")
    @GetMapping("/responseEntityByCustomConverter")
    public ResponseEntity<ChatResponse, ChatClientResponsesController.ActorFilms> responseEntityByCustomConverter(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .user(userMessage)
                .call()
                .responseEntity(new ChatClientResponsesController.CustomOutputConverter());
    }

    /**
     * 1. useProviderStructuredOutput()：第一层保障，交给大模型厂商原生能力，请求阶段就传递 JSON Schema，让模型底层强制输出合规 JSON，从源头降低格式错误概率；
     * 2. validateSchema()：第二层兜底校验重试；即便原生结构化输出偶尔出现异常，框架仍会校验、携带报错信息重试请求，双重提升结构化解析成功率。
     */
    @ApiSort(13)
    @Operation(summary = "返回 ResponseEntity（提供商原生结构化输出）", description = "用户消息：帮我生成一份xxx的影视作品清单")
    @GetMapping("/responseEntityByProviderNative")
    public ResponseEntity<ChatResponse, ChatClientResponsesController.ActorFilms> responseEntityByProviderNative(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .user(userMessage)
                .call()
                .responseEntity(ChatClientResponsesController.ActorFilms.class, entityParamSpec -> entityParamSpec
                        .useProviderStructuredOutput()
                        .validateSchema());
    }

    @ApiSort(14)
    @Operation(summary = "返回 ResponseEntity（带泛型）（提供商原生结构化输出）", description = "用户消息：帮我生成一份xxx和yyy的影视作品清单")
    @GetMapping("/responseEntityWithGenericsByProviderNative")
    public ResponseEntity<ChatResponse, List<ChatClientResponsesController.ActorFilms>> responseEntityWithGenericsByProviderNative(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .user(userMessage)
                .call()
                .responseEntity(new ParameterizedTypeReference<>() {}, entityParamSpec -> entityParamSpec
                        .useProviderStructuredOutput()
                        .validateSchema());
    }

    @ApiSort(15)
    @Operation(summary = "返回 ResponseEntity（自定义转换器）（提供商原生结构化输出）", description = "用户消息：帮我生成一份xxx的影视作品清单")
    @GetMapping("/responseEntityByCustomConverterAndProviderNative")
    public ResponseEntity<ChatResponse, ChatClientResponsesController.ActorFilms> responseEntityByCustomConverterAndProviderNative(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .user(userMessage)
                .call()
                .responseEntity(new ChatClientResponsesController.CustomOutputConverter(), entityParamSpec -> entityParamSpec
                        .useProviderStructuredOutput()
                        .validateSchema());
    }

}
