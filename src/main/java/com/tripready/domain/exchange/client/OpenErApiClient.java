package com.tripready.domain.exchange.client;

import com.tripready.domain.exchange.dto.OpenErApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@RequiredArgsConstructor
public class OpenErApiClient {

    private static final String API_URL = "https://open.er-api.com/v6/latest/KRW";

    private final RestClient restClient;

    public OpenErApiResponse fetchLatestRates() {
        return restClient.get()
                .uri(API_URL)
                .retrieve()
                .body(OpenErApiResponse.class);
    }
}