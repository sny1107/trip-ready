package com.tripready.domain.exchange.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.util.Map;

public record OpenErApiResponse(
        String result,
        @JsonProperty("base_code") String baseCode,
        @JsonProperty("time_last_update_unix") Long timeLastUpdateUnix,
        Map<String, BigDecimal> rates
) {
    public boolean isSuccess() {
        return "success".equalsIgnoreCase(result) && rates != null && !rates.isEmpty();
    }
}