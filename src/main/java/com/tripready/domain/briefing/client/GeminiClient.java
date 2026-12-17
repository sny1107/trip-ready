package com.tripready.domain.briefing.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Component
public class GeminiClient {

    private final RestClient restClient;
    private final String model;

    public GeminiClient(@Value("${gemini.url}") String url,
                        @Value("${gemini.api.key}") String apiKey,
                        @Value("${gemini.model}") String model) {
        this.model = model;
        this.restClient = RestClient.builder()
                .baseUrl(url)
                .defaultHeader("x-goog-api-key", apiKey)
                .build();
    }

    @SuppressWarnings("unchecked")
    public String generateJson(String prompt) {
        // 1) 구글이 요구하는 요청 모양 만들기
        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))),
                "generationConfig", Map.of(
                        "responseMimeType", "application/json",
                        "temperature", 0.4));

        // 2) POST 요청 보내기 → .../models/{모델명}:generateContent
        Map<String, Object> res = restClient.post()
                .uri("/{model}:generateContent", model)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);

        // 3) 응답에서 답변 텍스트만 꺼내기: candidates[0].content.parts[0].text
        var candidates = (List<Map<String, Object>>) res.get("candidates");
        var content = (Map<String, Object>) candidates.get(0).get("content");
        var parts = (List<Map<String, Object>>) content.get("parts");
        return (String) parts.get(0).get("text");
    }
}