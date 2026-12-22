package com.tripready.domain.mofa.client;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tripready.domain.mofa.dto.MofaAlarmApiResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

//(외교부 여행경보 호출 Client)

@Slf4j
@Component
@RequiredArgsConstructor
public class MofaAlarmClient {

    private static final String BASE_URL =
            "https://apis.data.go.kr/1262000/TravelAlarmService2/getTravelAlarmList2";

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    @Value("${api.mofa.service-key}")
    private String serviceKey;

    /**
     * 전체 국가 여행경보 목록 조회 (1회 호출로 전체 수신)
     */
    public MofaAlarmApiResponse fetchAllAlarms() {
        URI uri = UriComponentsBuilder.fromUriString(BASE_URL)
                .queryParam("serviceKey", serviceKey)
                .queryParam("returnType", "JSON")
                .queryParam("numOfRows", 500)
                .queryParam("pageNo", 1)
                .build()
                .encode()
                .toUri();

        return requestAndParse(uri);
    }

    /**
     * 특정 국가 1건 조회 (ISO 2자리 코드 기준, 예: JP, VN, GH)
     */
    public MofaAlarmApiResponse fetchByCountryIso(String countryIsoCode) {
        URI uri = UriComponentsBuilder.fromUriString(BASE_URL)
                .queryParam("serviceKey", serviceKey)
                .queryParam("returnType", "JSON")
                .queryParam("numOfRows", 10)
                .queryParam("pageNo", 1)
                .queryParam("cond[country_iso_alp2::EQ]", countryIsoCode.toUpperCase())
                .build()
                .encode()
                .toUri();

        return requestAndParse(uri);
    }

    private MofaAlarmApiResponse requestAndParse(URI uri) {
        try {
            String rawJson = restClient.get()
                    .uri(uri)
                    .retrieve()
                    .body(String.class);

            ObjectMapper safeMapper = objectMapper.copy()
                    .enable(DeserializationFeature.ACCEPT_EMPTY_STRING_AS_NULL_OBJECT);

            return safeMapper.readValue(rawJson, MofaAlarmApiResponse.class);
        } catch (Exception e) {
            log.error("[외교부 여행경보 API 호출/파싱 실패] message={}", e.getMessage());
            throw new IllegalStateException("외교부 여행경보 API 호출에 실패했습니다.", e);
        }
    }
}