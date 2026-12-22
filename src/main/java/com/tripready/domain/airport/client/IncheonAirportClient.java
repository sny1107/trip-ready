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
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.Set;

//(인천공항 출발 여객편 조회)

@Slf4j
@Component
@RequiredArgsConstructor
public class IncheonAirportClient {

    private static final String BASE_URL =
            "https://apis.data.go.kr/B551177/statusOfAllFltDeOdp/getFltDeparturesDeOdp";
    private static final int PAGE_SIZE = 1000;
    private static final int MAX_PAGES = 5;

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    @Value("${api.airport.service-key:${api.mofa.service-key}}")
    private String serviceKey;

    /**
     * 오늘 기준 인천공항(ICN) 출발 국제 여객편의 도착 공항 IATA 코드 목록을 수집
     */
    public Set<String> fetchActiveDestinationCodes() {
        String today = LocalDate.now(ZoneId.of("Asia/Seoul"))
                .format(DateTimeFormatter.BASIC_ISO_DATE);

        Set<String> destinationCodes = new HashSet<>();
        int pageNo = 1;

        while (pageNo <= MAX_PAGES) {
            URI uri = UriComponentsBuilder.fromUriString(BASE_URL)
                    .queryParam("serviceKey", serviceKey)
                    .queryParam("searchdtCode", "S")
                    .queryParam("searchDate", today)
                    .queryParam("searchFrom", "0000")
                    .queryParam("searchTo", "2400")
                    .queryParam("passengerOrCargo", "P")
                    .queryParam("type", "json")
                    .queryParam("numOfRows", PAGE_SIZE)
                    .queryParam("pageNo", pageNo)
                    .build()
                    .encode()
                    .toUri();

            JsonNode root = requestJson(uri);
            if (root == null) {
                break;
            }

            JsonNode header = root.path("response").path("header");
            if (!"00".equals(header.path("resultCode").asText())) {
                log.warn("[인천공항 API 비정상 응답] code={}, msg={}",
                        header.path("resultCode").asText(),
                        header.path("resultMsg").asText());
                break;
            }

            JsonNode body = root.path("response").path("body");
            JsonNode itemsNode = body.path("items");
            JsonNode itemArray = itemsNode.isArray() ? itemsNode : itemsNode.path("item");

            extractCodes(itemArray, destinationCodes);

            int totalCount = body.path("totalCount").asInt(0);
            int actualRows = body.path("numOfRows").asInt(PAGE_SIZE);
            if (actualRows <= 0 || pageNo * actualRows >= totalCount) {
                break;
            }
            pageNo++;
        }

        log.info("[인천공항 API 수집 완료] 확인된 도착 공항 수={}", destinationCodes.size());
        return destinationCodes;
    }

    private void extractCodes(JsonNode itemArray, Set<String> destinationCodes) {
        if (itemArray.isArray()) {
            for (JsonNode item : itemArray) {
                collectIfInternationalPassenger(item, destinationCodes);
            }
        } else if (itemArray.isObject()) {
            collectIfInternationalPassenger(itemArray, destinationCodes);
        }
    }

    private void collectIfInternationalPassenger(JsonNode item, Set<String> destinationCodes) {
        String typeOfFlight = item.path("typeOfFlight").asText("");
        String passengerOrCargo = item.path("passengerOrCargo").asText("");
        String airportCode = item.path("airportCode").asText("").trim().toUpperCase();

        boolean isInternational = typeOfFlight.isBlank() || "I".equalsIgnoreCase(typeOfFlight);
        boolean isCargo = "Cargo".equalsIgnoreCase(passengerOrCargo) || "C".equalsIgnoreCase(passengerOrCargo);

        if (isInternational && !isCargo && airportCode.length() == 3) {
            destinationCodes.add(airportCode);
        }
    }

    private JsonNode requestJson(URI uri) {
        try {
            String raw = restClient.get()
                    .uri(uri)
                    .retrieve()
                    .body(String.class);

            if (raw == null || !raw.trim().startsWith("{")) {
                log.error("[인천공항 API JSON 아님] raw={}",
                        raw != null ? raw.substring(0, Math.min(raw.length(), 200)) : "null");
                return null;
            }
            return objectMapper.readTree(raw);
        } catch (Exception e) {
            log.error("[인천공항 API 호출 실패] message={}", e.getMessage());
            return null;
        }
    }
}