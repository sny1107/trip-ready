package com.tripready.domain.mofa.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Collections;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record MofaVisaApiResponse(
        Response response
) {
    public boolean isSuccess() {
        return response != null
                && response.header() != null
                && "0".equals(response.header().resultCode());
    }

    public List<VisaItem> extractItems() {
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
    public record Items(List<VisaItem> item) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record VisaItem(
            Long id,
            @JsonProperty("country_nm") String countryNm,
            @JsonProperty("country_eng_nm") String countryEngNm,
            @JsonProperty("country_iso_alp2") String countryIsoAlp2,
            @JsonProperty("have_yn") String haveYn,
            @JsonProperty("gnrl_pspt_visa_yn") String gnrlPsptVisaYn,
            @JsonProperty("gnrl_pspt_visa_cn") String gnrlPsptVisaCn,
            @JsonProperty("nvisa_entry_evdc_cn") String nvisaEntryEvdcCn,
            String remark
    ) {}
}