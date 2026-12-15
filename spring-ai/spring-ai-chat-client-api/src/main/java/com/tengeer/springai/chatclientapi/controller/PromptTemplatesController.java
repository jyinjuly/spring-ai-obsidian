package com.tengeer.springai.chatclientapi.controller;

import com.tengeer.springai.common.config.springdoc.ApiSort;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.template.NoOpTemplateRenderer;
import org.springframework.ai.template.st.StTemplateRenderer;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 提示词模版
 */
@ApiSort(4)
@Slf4j
@Tag(name = "Prompt Templates", description = "提示词模版")
@RestController
@RequestMapping("/api/promptTemplates")
public class PromptTemplatesController {

    private final ChatClient chatClient;

    public PromptTemplatesController(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    @ApiSort(1)
    @Operation(summary = "默认模版解析", description = "用户消息：{演员}")
    @GetMapping("/stTemplateRenderer")
    public String stTemplateRenderer(@Parameter(name = "actor", description = "演员") @RequestParam(name = "actor") String actor) {
        return chatClient.prompt()
                .user(promptUserSpec -> promptUserSpec.text("列举五部由 {actor} 主演的电影名").param("actor", actor))
                .call()
                .content();
    }

    @ApiSort(2)
    @Operation(summary = "不使用模版解析")
    @GetMapping("/noOpTemplateRenderer")
    public String noOpTemplateRenderer() {
        return chatClient.prompt()
                .templateRenderer(new NoOpTemplateRenderer())
                .user("""
                    输出JSON示例：
                    {
                        "name": "NoOpTemplateRenderer",
                        "value": "不再默认解析 {}"
                    }
                    """)
                .call()
                .content();
    }

    @ApiSort(3)
    @Operation(summary = "自定义模版解析", description = "用户消息：{演员}")
    @GetMapping("/customTemplateRenderer")
    public String customTemplateRenderer(@Parameter(name = "actor", description = "演员") @RequestParam(name = "actor") String actor) {
        return chatClient.prompt()
                .user(promptUserSpec -> promptUserSpec.text("列举五部由 <actor> 主演的电影名").param("actor", actor))
                .templateRenderer(StTemplateRenderer.builder().startDelimiterToken('<').endDelimiterToken('>').build())
                .call()
                .content();
    }

}
