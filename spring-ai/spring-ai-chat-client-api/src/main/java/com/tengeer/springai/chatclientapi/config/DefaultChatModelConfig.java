package com.tengeer.springai.chatclientapi.config;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * ChatModel 主选择配置：当 classpath 上存在多个 ChatModel 实现时（如 DeepSeek + Anthropic），通过 @Primary 指定 DeepSeek 为首选。
 */
@Configuration
public class DefaultChatModelConfig {

    @Bean
    @Primary
    public ChatModel primaryChatModel(@Qualifier("deepSeekChatModel") ChatModel deepSeekChatModel) {
        return deepSeekChatModel;
    }

}
