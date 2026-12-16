package com.tripready.domain.mofa.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Collections;
import java.util.List;

//(실제 JSON 응답 매핑 DTO)

@JsonIgnoreProperties(ignoreUnknown = true)
public record MofaAlarmApiResponse(
        Response response
) {
    public boolean isSuccess() {
        return response != null
                && response.header() != null
                && "0".equals(response.header().resultCode());
    }

    public List<AlarmItem> extractItems() {
        if (response == null || response.body() == null
                || response.body().items() == null
                || response.body().items().item() == null) {
            return Collections.emptyList();
        }
        return response.body().items().item();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Response(Header header, Body body) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Header(String resultCode, String resultMsg) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Body(
            String dataType,
            Items items,
            Integer numOfRows,
            Integer pageNo,
            Integer totalCount
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Items(
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<AlarmItem> item
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AlarmItem(
            @JsonProperty("country_nm") String countryNm,
            @JsonProperty("country_eng_nm") String countryEngNm,
            @JsonProperty("country_iso_alp2") String countryIsoAlp2,
            @JsonProperty("alarm_lvl") String alarmLvl,
            @JsonProperty("region_ty") String regionTy,
            String remark,
            @JsonProperty("dang_map_download_url") String dangMapDownloadUrl,
            @JsonProperty("flag_download_url") String flagDownloadUrl,
            @JsonProperty("written_dt") String writtenDt
    ) {}
}