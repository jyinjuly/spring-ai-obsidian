package com.tengeer.springai.chatclientapi.config;

import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.util.List;

@Configuration
public class DefaultVectorStoreConfig {

    @Bean
    @Primary
    public VectorStore vectorStore(EmbeddingModel embeddingModel) {
        SimpleVectorStore vectorStore = SimpleVectorStore.builder(embeddingModel).build();
        vectorStore.add(List.of(new Document("""
                {
                    "name": "张三",
                    "age": 18,
                    "address": "河北省石家庄市长安区健康路33号"
                }
                """)));
        return vectorStore;
    }

}
