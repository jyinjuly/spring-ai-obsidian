package com.tengeer.springai.chatclientapi.controller;

import com.alibaba.fastjson.JSONObject;
import com.tengeer.springai.common.config.springdoc.ApiSort;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.ai.converter.StructuredOutputConverter;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.util.List;

/**
 * 对话客户端响应
 */
@ApiSort(3)
@Slf4j
@Tag(name = "ChatClient Responses", description = "对话客户端响应")
@RestController
@RequestMapping("/api/chatClientResponse")
public class ChatClientResponsesController {

    private final ChatClient chatClient;

    public ChatClientResponsesController(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    @ApiSort(1)
    @Operation(summary = "返回 ChatResponse", description = "用户消息：随便说点什么吧~")
    @GetMapping("/returnChatResponse")
    public ChatResponse returnChatResponse(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .user(userMessage)
                .call()
                .chatResponse();
    }

    @ApiSort(2)
    @Operation(summary = "返回实体", description = "用户消息：帮我生成一份xxx的影视作品清单")
    @GetMapping("/returnEntity")
    public ActorFilms returnEntity(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .user(userMessage)
                .call()
                .entity(ActorFilms.class);
    }

    /**
     * Java 泛型擦除，`List.class`只能告诉框架返回 List，没法告知集合内元素是`ActorFilms`，序列化会丢失元素类型，解析失败。
     * 所以 Spring AI 提供重载方法：`entity(ParameterizedTypeReference<T> type)`。
     */
    @ApiSort(3)
    @Operation(summary = "返回实体（带泛型）", description = "用户消息：帮我生成一份xxx和yyy的影视作品清单")
    @GetMapping("/returnEntityWithGenerics")
    public List<ActorFilms> returnEntityWithGenerics(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .user(userMessage)
                .call()
                .entity(new ParameterizedTypeReference<>() {
                });
    }

    @ApiSort(4)
    @Operation(summary = "返回实体（自定义转换器）", description = "用户消息：帮我生成一份xxx的影视作品清单")
    @GetMapping("/returnEntityByCustomConverter")
    public ActorFilms returnEntityByCustomConverter(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .user(userMessage)
                .call()
                .entity(new CustomOutputConverter());
    }

    /**
     * 1. useProviderStructuredOutput()：第一层保障，交给大模型厂商原生能力，请求阶段就传递 JSON Schema，让模型底层强制输出合规 JSON，从源头降低格式错误概率；
     * 2. validateSchema()：第二层兜底校验重试；即便原生结构化输出偶尔出现异常，框架仍会校验、携带报错信息重试请求，双重提升结构化解析成功率。
     */
    @ApiSort(5)
    @Operation(summary = "返回实体（提供商原生结构化输出）", description = "用户消息：帮我生成一份xxx的影视作品清单")
    @GetMapping("/returnEntityByProviderNative")
    public ActorFilms returnEntityByProviderNative(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .user(userMessage)
                .call()
                .entity(ActorFilms.class, entityParamSpec -> entityParamSpec
                                .useProviderStructuredOutput()
                                .validateSchema());
    }

    @ApiSort(6)
    @Operation(summary = "返回流式字符串", description = "用户消息：随便说点什么吧~")
    @GetMapping(value = "/returnStreamString", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> returnStreamString(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .user(userMessage)
                .stream()
                .content();
    }

    @ApiSort(7)
    @Operation(summary = "返回流式 ChatResponse", description = "用户消息：随便说点什么吧~")
    @GetMapping(value = "/returnStreamChatResponse", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ChatResponse> returnStreamChatResponse(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .user(userMessage)
                .stream()
                .chatResponse();
    }

    @ApiSort(8)
    @Operation(summary = "返回流式 StructuredOutput", description = "用户消息：帮我生成一份xxx和yyy的影视作品清单")
    @GetMapping(value = "/returnStreamStructuredOutput")
    public List<ActorFilms> returnStreamStructuredOutput(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        BeanOutputConverter<List<ActorFilms>> converter = new BeanOutputConverter<>(new ParameterizedTypeReference<>() {});

        Flux<String> flux = chatClient.prompt()
                .user(promptUserSpec -> promptUserSpec.text(userMessage + "{format}")
                        .param("format", converter.getFormat()))
                .stream()
                .content();

        String content = String.join("", flux.collectList().block());
        return converter.convert(content);
    }

    public record ActorFilms(String actor, List<String> movies) {}

    /**
     * 自定义转换器
     */
    public static class CustomOutputConverter implements StructuredOutputConverter<ActorFilms> {

        /**
         * 返回提示词片段，会自动拼接到发给大模型的prompt里，告诉模型输出格式
         */
        @Override
        public String getFormat() {
            return "请输出JSON格式，字段包含actor,movies";
        }

        /**
         * EntityParamSpec#validateSchema() 强制要求必须具备
         */
        @Override
        public String getJsonSchema() {
            BeanOutputConverter<ActorFilms> converter = new BeanOutputConverter<>(ActorFilms.class);
            return converter.getJsonSchema();
        }

        @Override
        public ActorFilms convert(String source) {
            source = source.replace("```json", "");
            source = source.replace("```", "");
            return JSONObject.parseObject(source, ActorFilms.class);
        }
    }

}
