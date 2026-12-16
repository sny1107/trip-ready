package com.tripready.domain.mofa.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tripready.domain.mofa.dto.MofaVisaApiResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

@Slf4j
@Component
@RequiredArgsConstructor
public class MofaEntryClient {

    private static final String BASE_URL =
            "https://apis.data.go.kr/1262000/EntranceVisaService2/getEntranceVisaList2";

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    @Value("${api.mofa.service-key}")
    private String serviceKey;

    /**
     * 전체 국가 목록 조회 (numOfRows=300으로 1회 호출 시 약 225개국 전체 수신)
     */
    public MofaVisaApiResponse fetchAllVisaRequirements() {
        URI uri = UriComponentsBuilder.fromUriString(BASE_URL)
                .queryParam("serviceKey", serviceKey)
                .queryParam("returnType", "JSON")
                .queryParam("numOfRows", 300)
                .queryParam("pageNo", 1)
                .build()
                .encode()
                .toUri();

        return requestAndParse(uri);
    }

    /**
     * 특정 국가 1건 조회 (ISO 2자리 코드 기준, 예: JP, VN, GH)
     */
    public MofaVisaApiResponse fetchByCountryIso(String countryIsoCode) {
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

    private MofaVisaApiResponse requestAndParse(URI uri) {
        try {
            String rawJson = restClient.get()
                    .uri(uri)
                    .retrieve()
                    .body(String.class);

            return objectMapper.readValue(rawJson, MofaVisaApiResponse.class);
        } catch (Exception e) {
            log.error("[외교부 API 호출/파싱 실패] message={}", e.getMessage());
            throw new IllegalStateException("외교부 입국허가요건 API 호출에 실패했습니다.", e);
        }
    }
}