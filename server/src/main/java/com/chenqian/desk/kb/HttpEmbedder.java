package com.chenqian.desk.kb;

import com.chenqian.desk.common.Json;
import com.chenqian.desk.config.AppProps;
import tools.jackson.databind.JsonNode;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

/** 真的向量模型，走各家都兼容的 /embeddings 接口。配了 AI_EMBED_MODEL 才会用 */
public class HttpEmbedder implements Embedder {

    private final AppProps.Ai config;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public HttpEmbedder(AppProps.Ai config) {
        this.config = config;
    }

    @Override
    public String name() {
        String name = "http-" + config.embedModel();
        return name.length() > 40 ? name.substring(0, 40) : name;
    }

    @Override
    public float[] embed(String text) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(config.baseUrl().replaceAll("/$", "") + "/embeddings"))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + config.apiKey())
                .POST(HttpRequest.BodyPublishers.ofString(Json.write(Map.of("model", config.embedModel(), "input", text))))
                .build();
        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IllegalStateException("向量模型返回 " + response.statusCode());
            }
            JsonNode list = Json.tree(response.body()).path("data").path(0).path("embedding");
            float[] v = new float[list.size()];
            for (int i = 0; i < v.length; i++) {
                v[i] = (float) list.path(i).asDouble();
            }
            return LocalEmbedder.normalize(v);
        } catch (IOException e) {
            throw new IllegalStateException("连不上向量模型：" + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("被中断了", e);
        }
    }
}
