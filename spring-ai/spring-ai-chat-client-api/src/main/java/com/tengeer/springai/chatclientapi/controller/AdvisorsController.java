package com.tengeer.springai.chatclientapi.controller;

import com.alibaba.fastjson.JSONObject;
import com.tengeer.springai.common.config.springdoc.ApiSort;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.client.AdvisorParams;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.client.advisor.api.AdvisorChain;
import org.springframework.ai.chat.client.advisor.api.BaseAdvisor;
import org.springframework.ai.chat.client.advisor.api.ToolAdvisor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 顾问
 */
@ApiSort(10)
@Slf4j
@Tag(name = "Advisors", description = "顾问")
@RestController
@RequestMapping("/api/advisors")
public class AdvisorsController {

    private final ChatClient chatClient;
    private final ChatMemory chatMemory;
    private final VectorStore vectorStore;

    public AdvisorsController(ChatClient.Builder builder, ChatMemory chatMemory, VectorStore vectorStore) {
        chatClient = builder.build();
        this.chatMemory = chatMemory;
        this.vectorStore = vectorStore;
    }

    @ApiSort(1)
    @Operation(summary = "对话客户端中的顾问配置", description = "用户消息：介绍一下张三和李四")
    @GetMapping("/advisorConfigurationInChatClient")
    public String advisorConfigurationInChatClient(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .advisors(advisorSpec -> advisorSpec
                        .advisors(
                                MessageChatMemoryAdvisor.builder(chatMemory).build(), // 将对话历史记录添加到提示中
                                QuestionAnswerAdvisor.builder(vectorStore).build() // RAG：根据当前的用户消息和添加的对话历史记录去向量库检索 → 把检索到的文档拼入 Prompt
                        ).param(ChatMemory.CONVERSATION_ID, "123123"))
                .user(userMessage)
                .call()
                .content();
    }

    @ApiSort(2)
    @Operation(summary = "日志顾问", description = "用户消息：随便说点什么吧~")
    @GetMapping("/logging")
    public String logging(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        // logging.level.org.springframework.ai.chat.client.advisor=DEBUG
        SimpleLoggerAdvisor simpleLoggerAdvisor = new SimpleLoggerAdvisor(
                request -> "You can record something about the ChatClientRequest here.",
                response -> "You can record something about the ChatResponse here.",
                0
        );
        return chatClient.prompt()
                .advisors(advisorSpec -> advisorSpec
                        .advisors(simpleLoggerAdvisor))
                .user(userMessage)
                .call()
                .content();
    }

    /**
     * ToolCallingAdvisor is auto-registered.
     * The ToolCallingAdvisor is registered at Ordered.HIGHEST_PRECEDENCE + 300 by default.
     * {@link org.springframework.core.Ordered#HIGHEST_PRECEDENCE} 属于理论上的最高优先级，+300 也属于较高优先级
     */
    @ApiSort(3)
    @Operation(summary = "工具调用顾问（默认自动注册）", description = "用户消息：明天星期几？")
    @GetMapping("/toolCalling")
    public String toolCalling(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .tools(new DateTimeTools())
                .user(userMessage)
                .call()
                .content();
    }

    /**
     * 该方法演示的是单次禁用，
     * 全局禁用配置：spring.ai.chat.client.tool-calling.enabled=false
     */
    @ApiSort(4)
    @Operation(summary = "工具调用顾问（禁用自动注册）", description = "用户消息：明天星期几？")
    @GetMapping("/disabledAutoRegistrationToolCalling")
    public String disabledAutoRegistrationToolCalling(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .tools(new DateTimeTools())
                .advisors(AdvisorParams.toolCallingAdvisorAutoRegister(false))
                .user(userMessage)
                .call()
                .content();
    }

    /**
     * 你可以提供自定义 ToolCallingAdvisor（或是任意实现了 ToolAdvisor 接口的 Advisor）
     * 此时 ToolCallingAdvisor 自动注册机制会被自动禁用，原因是 Advisor 链中已经存在一个ToolAdvisor实现
     */
    @ApiSort(5)
    @Operation(summary = "工具调用顾问（自定义工具顾问）", description = "用户消息：明天星期几？")
    @GetMapping("/customToolAdvisor")
    public String customToolAdvisor(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .tools(new DateTimeTools())
                .advisors(new CustomToolAdvisor())
                .user(userMessage)
                .call()
                .content();
    }

    @ApiSort(6)
    @Operation(summary = "重读顾问", description = "随便说点什么吧~")
    @GetMapping("/reReading")
    public String reReading(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .advisors(new ReReadingAdvisor())
                .user(userMessage)
                .call()
                .content();
    }

    @ApiSort(7)
    @Operation(summary = "顾问上下文", description = "随便说点什么吧~")
    @GetMapping("/adviseContext")
    public String adviseContext(@Parameter(name = "userMessage", description = "用户消息") @RequestParam(name = "userMessage") String userMessage) {
        return chatClient.prompt()
                .advisors(advisorSpec -> advisorSpec.advisors(new ContextAdvisor()).param("advisor_context_key", "advisor_context_value"))
                .user(userMessage)
                .call()
                .content();
    }

    static class DateTimeTools {

        @Tool(name = "GetCurrentDateTime", description = "Get the current date and time in the user's timezone")
        public String getCurrentDateTime() {
            return LocalDateTime.now()
                    .atZone(LocaleContextHolder.getTimeZone().toZoneId())
                    .toString();
        }
    }

    static class CustomToolAdvisor implements ToolAdvisor {

        @Override
        public String getName() {
            return "CustomToolAdvisor";
        }

        @Override
        public int getOrder() {
            return 0;
        }
    }

    /**
     * 《重读提升大型语言模型推理能力》（https://arxiv.org/pdf/2309.06275）一文介绍了一种名为重读（Re2）的技术，
     * 该技术可以提升大型语言模型的推理能力，Re2 技术需要对输入提示进行如下增强。
     */
    static class ReReadingAdvisor implements BaseAdvisor {

        private static final String DEFAULT_RE2_ADVISE_TEMPLATE = """
                {re2_input_query}
                Read the question again: {re2_input_query}
                """;

        private final int order = 0;

        @Override
        public ChatClientRequest before(ChatClientRequest chatClientRequest, AdvisorChain advisorChain) {
            String reReadUserText =  PromptTemplate.builder()
                    .template(DEFAULT_RE2_ADVISE_TEMPLATE)
                    .variables(Map.of("re2_input_query", chatClientRequest.prompt().getUserMessage().getText()))
                    .build()
                    .render();

            return chatClientRequest.mutate()
                    .prompt(chatClientRequest.prompt().augmentUserMessage(reReadUserText))
                    .build();
        }

        @Override
        public ChatClientResponse after(ChatClientResponse chatClientResponse, AdvisorChain advisorChain) {
            return chatClientResponse;
        }

        @Override
        public int getOrder() {
            return this.order;
        }
    }

    static class ContextAdvisor implements BaseAdvisor {

        private final int order = 0;

        @Override
        public ChatClientRequest before(ChatClientRequest chatClientRequest, AdvisorChain advisorChain) {
            Map<String, @Nullable Object> context = chatClientRequest.context();
            log.info("Advisors context before advising: {}", JSONObject.toJSONString(context));
            return chatClientRequest;
        }

        @Override
        public ChatClientResponse after(ChatClientResponse chatClientResponse, AdvisorChain advisorChain) {
            Map<String, @Nullable Object> context = chatClientResponse.context();
            log.info("Advisors context after advising: {}", JSONObject.toJSONString(context));
            return chatClientResponse;
        }

        @Override
        public int getOrder() {
            return this.order;
        }
    }

}
