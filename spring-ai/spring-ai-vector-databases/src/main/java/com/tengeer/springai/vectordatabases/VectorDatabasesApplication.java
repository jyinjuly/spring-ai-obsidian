package com.tengeer.springai.vectordatabases;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/**
 * Spring AI Vector Databases 启动类
 */
@Slf4j
@SpringBootApplication
public class VectorDatabasesApplication {

    public static void main(String[] args) {
        SpringApplication.run(VectorDatabasesApplication.class, args);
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
