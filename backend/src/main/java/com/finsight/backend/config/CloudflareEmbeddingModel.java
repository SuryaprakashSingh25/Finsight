package com.finsight.backend.config;

import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.AbstractEmbeddingModel;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
@Profile("prod")
public class CloudflareEmbeddingModel extends AbstractEmbeddingModel {

    private final RestClient restClient;
    private final String accountId;
    private final String model;

    public CloudflareEmbeddingModel(
            @Value("${cloudflare.ai.account-id}") String accountId,
            @Value("${cloudflare.ai.api-token}") String apiToken,
            @Value("${cloudflare.ai.embedding-model:@cf/baai/bge-base-en-v1.5}") String model
    ) {
        this.accountId = accountId;
        this.model = model;
        this.restClient = RestClient.builder()
                .baseUrl("https://api.cloudflare.com/client/v4/accounts")
                .defaultHeader("Authorization", "Bearer " + apiToken)
                .build();
    }

    @Override
    public EmbeddingResponse call(EmbeddingRequest request) {
        List<String> texts = request.getInstructions();
        if (texts == null || texts.isEmpty()) {
            return new EmbeddingResponse(List.of());
        }

        CloudflareEmbeddingResponse apiResponse = restClient.post()
                .uri("/{accountId}/ai/run/{model}", accountId, model)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("text", texts, "pooling", "cls"))
                .retrieve()
                .body(CloudflareEmbeddingResponse.class);

        if (apiResponse == null || !apiResponse.success() || apiResponse.result() == null) {
            throw new IllegalStateException("Cloudflare Workers AI embedding request failed");
        }

        List<List<Double>> vectors = apiResponse.result().data();
        List<Embedding> embeddings = new ArrayList<>(vectors.size());
        for (int i = 0; i < vectors.size(); i++) {
            List<Double> vec = vectors.get(i);
            float[] floatArray = new float[vec.size()];
            for (int j = 0; j < vec.size(); j++) {
                floatArray[j] = vec.get(j).floatValue();
            }
            embeddings.add(new Embedding(floatArray, i));
        }

        return new EmbeddingResponse(embeddings);
    }

    @Override
    public float[] embed(Document document) {
        return embed(document.getText());
    }

    private record CloudflareEmbeddingResponse(
            boolean success,
            Result result
    ) {
        private record Result(
                List<List<Integer>> shape,
                List<List<Double>> data
        ) {}
    }
}