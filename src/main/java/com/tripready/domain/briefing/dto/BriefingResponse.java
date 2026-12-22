package com.tripready.domain.briefing.dto;

import java.util.List;

public record BriefingResponse(
        List<String> tags,
        List<Precaution> precautions,
        List<AlternativeCityDto> alternatives,
        boolean aiGenerated
) {
    public record Precaution(String icon, String title, String desc) {}
}