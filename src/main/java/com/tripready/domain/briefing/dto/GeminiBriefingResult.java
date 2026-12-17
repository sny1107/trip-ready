package com.tripready.domain.briefing.dto;

import java.util.List;

public record GeminiBriefingResult(
        List<String> tags,
        List<BriefingResponse.Precaution> precautions,
        List<Long> alternativeCityIds
) {}