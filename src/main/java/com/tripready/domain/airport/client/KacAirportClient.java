package com.tripready.domain.airport.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.HashSet;
import java.util.Set;

//(한국공항공사 지방공항 국제선 출발 조회)

@Slf4j
@Component
@RequiredArgsConstructor
public class KacAirportClient {

    private static final String BASE_URL =
            "https://apis.data.go.kr/B551178/flight-status/info";
    private static final int PAGE_SIZE = 500;
    private static final int MAX_PAGES = 15;

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    @Value("${api.airport.service-key:${api.mofa.service-key}}")
    private String serviceKey;

    public record RoutePair(String depAirportCode, String arrAirportCode) {}

    /**
     * 한국공항공사 관할 공항(김포·김해·청주·대구·제주 등)의 국제선 출발 (출발공항, 도착공항) 쌍 수집
     */
    public Set<RoutePair> fetchActiveInternationalRoutes() {
        Set<RoutePair> routePairs = new HashSet<>();
        int pageNo = 1;

        while (pageNo <= MAX_PAGES) {
            URI uri = UriComponentsBuilder.fromUriString(BASE_URL)
                    .queryParam("serviceKey", serviceKey)
                    .queryParam("schLineType", "I")
                    .queryParam("schIOType", "O")
                    .queryParam("schStTime", "0000")
                    .queryParam("schEdTime", "2400")
                    .queryParam("pageNo", pageNo)
                    .queryParam("numOfRows", PAGE_SIZE)
                    .queryParam("type", "json")
                    .build()
                    .encode()
                    .toUri();

            JsonNode root = requestJson(uri);
            if (root == null) {
                break;
            }

            JsonNode header = root.path("response").path("header");
            if (!"00".equals(header.path("resultCode").asText())) {
                log.warn("[한국공항공사 API 비정상 응답] code={}, msg={}",
                        header.path("resultCode").asText(),
                        header.path("resultMsg").asText());
                break;
            }

            JsonNode body = root.path("response").path("body");
            JsonNode itemsNode = body.path("items");
            JsonNode itemArray = itemsNode.isArray() ? itemsNode : itemsNode.path("item");

            extractPairs(itemArray, routePairs);

            int totalCount = body.path("totalCount").asInt(0);
            int actualRows = body.path("numOfRows").asInt(PAGE_SIZE);
            if (actualRows <= 0 || pageNo * actualRows >= totalCount) {
                break;
            }
            pageNo++;
        }

        log.info("[한국공항공사 API 수집 완료] 확인된 국제선 노선 쌍={}", routePairs.size());
        return routePairs;
    }

    private void extractPairs(JsonNode itemArray, Set<RoutePair> routePairs) {
        if (itemArray.isArray()) {
            for (JsonNode item : itemArray) {
                collectIfInternationalDeparture(item, routePairs);
            }
        } else if (itemArray.isObject()) {
            collectIfInternationalDeparture(itemArray, routePairs);
        }
    }

    private void collectIfInternationalDeparture(JsonNode item, Set<RoutePair> routePairs) {
        String line = item.path("line").asText("");
        String io = item.path("io").asText("");

        // KAC /info 응답 기준: airport = 국내 기준공항(출발), city = 상대 해외공항(도착)
        String depCode = item.path("airport").asText("").trim().toUpperCase();
        String arrCode = item.path("city").asText("").trim().toUpperCase();

        boolean isInternational = line.isBlank() || line.contains("국제") || "I".equalsIgnoreCase(line);
        boolean isDeparture = io.isBlank() || "O".equalsIgnoreCase(io);

        if (isInternational && isDeparture && depCode.length() == 3 && arrCode.length() == 3) {
            routePairs.add(new RoutePair(depCode, arrCode));
        }
    }

    private JsonNode requestJson(URI uri) {
        try {
            String raw = restClient.get()
                    .uri(uri)
                    .retrieve()
                    .body(String.class);

            if (raw == null || !raw.trim().startsWith("{")) {
                log.error("[한국공항공사 API JSON 아님] raw={}",
                        raw != null ? raw.substring(0, Math.min(raw.length(), 200)) : "null");
                return null;
            }
            return objectMapper.readTree(raw);
        } catch (Exception e) {
            log.error("[한국공항공사 API 호출 실패] message={}", e.getMessage());
            return null;
        }
    }
}