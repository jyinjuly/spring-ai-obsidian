package com.tengeer.springai.chatclientapi;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Spring AI Chat Client API 启动类
 */
@Slf4j
@SpringBootApplication
public class ChatClientAPIApplication {

    public static void main(String[] args) {
        SpringApplication.run(ChatClientAPIApplication.class, args);
    }

}
