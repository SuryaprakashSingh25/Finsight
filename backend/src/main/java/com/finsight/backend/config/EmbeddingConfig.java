package com.finsight.backend.config;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;

@Configuration
public class EmbeddingConfig {

    @Bean
    @Primary
    @Profile("!prod")
    public EmbeddingModel localEmbeddingModel(
            @Qualifier("ollamaEmbeddingModel") EmbeddingModel ollamaEmbeddingModel
    ) {
        return ollamaEmbeddingModel;
    }

    @Bean
    @Primary
    @Profile("prod")
    public EmbeddingModel prodEmbeddingModel(CloudflareEmbeddingModel cloudflareEmbeddingModel) {
        return cloudflareEmbeddingModel;
    }
}