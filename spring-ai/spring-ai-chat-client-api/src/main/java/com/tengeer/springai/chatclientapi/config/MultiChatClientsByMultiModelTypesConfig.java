package com.tengeer.springai.chatclientapi.config;

import io.micrometer.observation.ObservationRegistry;
import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.chat.client.advisor.observation.AdvisorObservationConvention;
import org.springframework.ai.chat.client.observation.ChatClientObservationConvention;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.deepseek.DeepSeekChatModel;
import org.springframework.ai.model.chat.client.autoconfigure.ChatClientBuilderConfigurer;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 适用于不同模型类型的对话客户端
 */
@Configuration
public class MultiChatClientsByMultiModelTypesConfig {

    /*
     *  一、直接注入（必须存在，否则启动报错）
     *
     *   1. DeepSeekChatModel deepSeekChatModel
     *
     *   来源：Spring AI 的 DeepSeek 自动配置
     *
     *   整个链条是：
     *
     *   pom.xml 引入依赖
     *     └─ spring-ai-starter-model-deepseek
     *          └─ 内部包含 DeepSeekChatModel 类 + 对应的 AutoConfiguration
     *
     *   application.yml 提供配置
     *     └─ spring.ai.deepseek.chat.api-key: sk-a87e9...
     *
     *   Spring Boot 启动时
     *     └─ DeepSeekChatAutoConfiguration 读取 yml 配置
     *          └─ 创建 DeepSeekChatModel Bean（Bean 名 = "deepSeekChatModel"）
     *               └─ 这个 Bean 实现了 ChatModel 接口
     *
     *   DeepSeekChatModel 封装了 DeepSeek API 的调用逻辑（API 地址、API Key、模型参数等），全部从 application.yml 的 spring.ai.deepseek.* 配置项读取。
     *
     *   ▎ 为什么方法参数写 DeepSeekChatModel 而不是 ChatModel？
     *   ▎ 因为 classpath 上同时存在 DeepSeekChatModel 和 AnthropicChatModel（都实现了 ChatModel），用具体类型可以精确匹配，避免 Spring 不知道注入哪个而报 NoUniqueBeanDefinitionException。
     *
     *   2. ChatClientBuilderConfigurer configurer
     *
     *   来源：Spring AI 的 Chat Client 自动配置
     *
     *   来自包 org.springframework.ai.model.chat.client.autoconfigure。Spring AI 的 ChatClientAutoConfiguration 自动创建了这个 Bean，它的作用是：
     *
     *   - 为 ChatClient.Builder 提供默认的定制逻辑（如默认的 advisors、默认的 observation 设置等）
     *   - 调用 configurer.configure(builder) 相当于把 Spring Boot 自动配置的通用设置应用到 builder 上
     *
     *   ---
     *   二、ObjectProvider 包装注入（可选依赖）
     *
     *   ObjectProvider<T> 是 Spring 4.3+ 提供的延迟、可选注入机制。它的语义是："有这个 Bean 就用，没有也不报错，由代码自行决定兜底策略。"
     *
     *   3. ObjectProvider<ObservationRegistry> observationRegistry
     *
     *   来源：Micrometer 可观测性框架（由 spring-boot-starter-web 间接引入）
     *
     *   ObservationRegistry 是 Micrometer 1.10+ 的核心组件，用于管理应用程序的指标采集和链路追踪（metrics + tracing）。
     *
     *   使用方式（见 buildChatClient）：
     *   observationRegistry.getIfUnique(() -> ObservationRegistry.NOOP)
     *   - getIfUnique() — 当且仅当容器中有恰好一个 ObservationRegistry 时才返回它
     *   - 如果 0 个或多个（不唯一），返回兜底值 ObservationRegistry.NOOP（空实现，不做任何观测）
     *
     *   4. ObjectProvider<ChatClientObservationConvention> chatClientObservationConvention
     *
     *   来源：Spring AI 或用户自定义
     *
     *   这是 Spring AI 定义的观测约定接口，允许自定义 ChatClient 的观测指标命名和标签。通常情况下用户不会定义这个 Bean，所以用 ObjectProvider 包装：
     *
     *   chatClientObservationConvention.getIfUnique()  // 有就用，没有返回 null
     *
     *   5. ObjectProvider<AdvisorObservationConvention> advisorObservationConvention
     *
     *   来源：Spring AI 或用户自定义
     *
     *   与上面类似，但应用于 Advisor（如 ToolCallingAdvisor）的观测约定。同样是可选依赖。
     *
     *   6. ObjectProvider<ToolCallingAdvisor.Builder<?>> toolCallingAdvisorBuilder
     *
     *   来源：Spring AI 的工具调用自动配置
     *
     *   当 classpath 上启用了 Function Calling 支持时，Spring AI 会自动创建一个 ToolCallingAdvisor.Builder Bean。ToolCallingAdvisor 是一个 ChatClient Advisor，负责自动将工具定义发送给模型并处理工具调用响应。
     *
     *   toolCallingAdvisorBuilder.getIfAvailable()  // 可用就拿第一个，没有返回 null
     *
     *   ---
     *   三、完整注入流程图
     *
     *   ┌─────────────────────────────────────────────────────────────┐
     *   │                    Spring IoC 容器                           │
     *   │                                                             │
     *   │  ┌─ application.yml ──────────────────────────────────┐     │
     *   │  │ spring.ai.deepseek.chat.api-key                    │     │
     *   │  │ spring.ai.anthropic.base-url                       │     │
     *   │  └────────────────────┬───────────────────────────────┘     │
     *   │                       │ 读取配置                             │
     *   │  ┌────────────────────▼───────────────────────────────┐     │
     *   │  │ DeepSeekAutoConfiguration                          │     │
     *   │  │   → 创建 DeepSeekChatModel Bean                     │     │
     *   │  │                                                    │     │
     *   │  │ AnthropicAutoConfiguration                         │     │
     *   │  │   → 创建 AnthropicChatModel Bean                    │     │
     *   │  └────────────────────┬───────────────────────────────┘     │
     *   │                       │                                     │
     *   │  ┌────────────────────▼───────────────────────────────┐     │
     *   │  │ ChatClientAutoConfiguration                        │     │
     *   │  │   → 创建 ChatClientBuilderConfigurer Bean           │     │
     *   │  │   → 创建 ChatClient.Builder Bean                    │     │
     *   │  │   → 创建 ToolCallingAdvisor.Builder Bean (可选)     │     │
     *   │  └────────────────────┬───────────────────────────────┘     │
     *   │                       │                                     │
     *   │  ┌────────────────────▼───────────────────────────────┐     │
     *   │  │ Spring Boot Actuator / Micrometer                   │     │
     *   │  │   → 创建 ObservationRegistry Bean (可选)            │     │
     *   │  └────────────────────┬───────────────────────────────┘     │
     *   │                       │                                     │
     *   │  ┌────────────────────▼───────────────────────────────┐     │
     *   │  │ ChatClientByDifferentModelTypeConfig                │     │
     *   │  │   deepseekChatClient(...) ← 6个参数全部由容器注入     │     │
     *   │  │       │                                             │     │
     *   │  │       ▼ 调用 buildChatClient()                       │     │
     *   │  │       │ ChatClient.builder(deepSeekChatModel, ...)   │     │
     *   │  │       │ configurer.configure(builder)               │     │
     *   │  │       │ builder.build()                             │     │
     *   │  │       ▼                                             │     │
     *   │  │   返回 ChatClient Bean (名="deepseekChatClient")     │     │
     *   │  └─────────────────────────────────────────────────────┘     │
     *   └─────────────────────────────────────────────────────────────┘
     *
     *   四、关键总结
     *
     *   ┌─────────────────────────────────┬───────────────────────────────┬────────┬─────────────────────────┐
     *   │              参数               │             来源              │ 必要性 │        获取策略         │
     *   ├─────────────────────────────────┼───────────────────────────────┼────────┼─────────────────────────┤
     *   │ DeepSeekChatModel               │ Spring AI 自动配置 + yml      │ 必须   │ 直接注入                │
     *   ├─────────────────────────────────┼───────────────────────────────┼────────┼─────────────────────────┤
     *   │ ChatClientBuilderConfigurer     │ Spring AI ChatClient 自动配置 │ 必须   │ 直接注入                │
     *   ├─────────────────────────────────┼───────────────────────────────┼────────┼─────────────────────────┤
     *   │ ObservationRegistry             │ Micrometer（Actuator）        │ 可选   │ getIfUnique() → NOOP    │
     *   ├─────────────────────────────────┼───────────────────────────────┼────────┼─────────────────────────┤
     *   │ ChatClientObservationConvention │ 用户自定义                    │ 可选   │ getIfUnique() → null    │
     *   ├─────────────────────────────────┼───────────────────────────────┼────────┼─────────────────────────┤
     *   │ AdvisorObservationConvention    │ 用户自定义                    │ 可选   │ getIfUnique() → null    │
     *   ├─────────────────────────────────┼───────────────────────────────┼────────┼─────────────────────────┤
     *   │ ToolCallingAdvisor.Builder      │ Spring AI 工具调用自动配置    │ 可选   │ getIfAvailable() → null │
     *   └─────────────────────────────────┴───────────────────────────────┴────────┴─────────────────────────┘
     *
     *   这种 ObjectProvider 的设计使 ChatClient 具备渐进增强的能力：有观测组件就自动启用监控，有 ToolCalling 就自动支持函数调用，什么都没有也能正常工作。
     */
    @Bean
    public ChatClient deepseekChatClient(DeepSeekChatModel deepSeekChatModel, ChatClientBuilderConfigurer configurer,
                                         ObjectProvider<ObservationRegistry> observationRegistry,
                                         ObjectProvider<ChatClientObservationConvention> chatClientObservationConvention,
                                         ObjectProvider<AdvisorObservationConvention> advisorObservationConvention,
                                         ObjectProvider<ToolCallingAdvisor.Builder<?>> toolCallingAdvisorBuilder) {
        return buildChatClient(deepSeekChatModel, configurer, observationRegistry,
                chatClientObservationConvention, advisorObservationConvention, toolCallingAdvisorBuilder);
    }

    @Bean
    public ChatClient minimaxChatClient(AnthropicChatModel anthropicChatModel, ChatClientBuilderConfigurer configurer,
                                         ObjectProvider<ObservationRegistry> observationRegistry,
                                         ObjectProvider<ChatClientObservationConvention> chatClientObservationConvention,
                                         ObjectProvider<AdvisorObservationConvention> advisorObservationConvention,
                                         ObjectProvider<ToolCallingAdvisor.Builder<?>> toolCallingAdvisorBuilder) {
        return buildChatClient(anthropicChatModel, configurer, observationRegistry,
                chatClientObservationConvention, advisorObservationConvention, toolCallingAdvisorBuilder);
    }

    private ChatClient buildChatClient(ChatModel chatModel, ChatClientBuilderConfigurer configurer,
                                       ObjectProvider<ObservationRegistry> observationRegistry,
                                       ObjectProvider<ChatClientObservationConvention> chatClientObservationConvention,
                                       ObjectProvider<AdvisorObservationConvention> advisorObservationConvention,
                                       ObjectProvider<ToolCallingAdvisor.Builder<?>> toolCallingAdvisorBuilder) {
        ChatClient.Builder builder = ChatClient.builder(chatModel,
                observationRegistry.getIfUnique(() -> ObservationRegistry.NOOP),
                chatClientObservationConvention.getIfUnique(),
                advisorObservationConvention.getIfUnique(),
                toolCallingAdvisorBuilder.getIfAvailable());

        return configurer.configure(builder).build();
    }

}
