package com.tengeer.springai.chatclientapi.config;

import io.micrometer.observation.ObservationRegistry;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.chat.client.advisor.observation.AdvisorObservationConvention;
import org.springframework.ai.chat.client.observation.ChatClientObservationConvention;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.model.chat.client.autoconfigure.ChatClientBuilderConfigurer;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 多个与 OpenAI 兼容的 API 端点
 */
@Configuration
public class MultiChatClientsByMultiOpenAIEndpointsConfig {

    /**
     * 读取配置文件，自动配置的 glm chat model
     */
    @Bean
    public ChatClient glmChatClient(OpenAiChatModel glmChatModel, ChatClientBuilderConfigurer configurer,
                                     ObjectProvider<ObservationRegistry> observationRegistry,
                                     ObjectProvider<ChatClientObservationConvention> chatClientObservationConvention,
                                     ObjectProvider<AdvisorObservationConvention> advisorObservationConvention,
                                     ObjectProvider<ToolCallingAdvisor.Builder<?>> toolCallingAdvisorBuilder) {
        return buildChatClient(glmChatModel, configurer, observationRegistry,
                chatClientObservationConvention, advisorObservationConvention, toolCallingAdvisorBuilder);
    }

    /**
     * 手动配置的 kimi chat model
     */
    @Bean
    public ChatClient kimiChatClient(ChatClientBuilderConfigurer configurer,
                                     ObjectProvider<ObservationRegistry> observationRegistry,
                                     ObjectProvider<ChatClientObservationConvention> chatClientObservationConvention,
                                     ObjectProvider<AdvisorObservationConvention> advisorObservationConvention,
                                     ObjectProvider<ToolCallingAdvisor.Builder<?>> toolCallingAdvisorBuilder) {
        OpenAiChatModel kimiChatModel = OpenAiChatModel.builder()
                .options(OpenAiChatOptions.builder()
                        .baseUrl("https://api.moonshot.cn/v1")
                        .apiKey("sk-UeSLoxbEhr9U5NJXG1jumfvkVXMrT7VGQ9U0G8QVl1YWA8S1")
                        .model("kimi-k3")
                        .build())
                .build();

        return buildChatClient(kimiChatModel, configurer, observationRegistry,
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
