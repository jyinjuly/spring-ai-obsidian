package com.tengeer.springai.developmenttimeservices;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/**
 * Spring AI Development Time Services 启动类
 */
@Slf4j
@SpringBootApplication
public class DevelopmentTimeServicesApplication {

    public static void main(String[] args) {
        SpringApplication.run(DevelopmentTimeServicesApplication.class, args);
    }

    @Bean
    public CommandLineRunner runner(ChatClient.Builder builder) {
        return args -> {
            ChatClient chatClient = builder.build();
            log.info(chatClient
                    .prompt()
                    .user("一句话介绍一下你自己吧！")
                    .call().content());
        };
    }

}
