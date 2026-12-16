package com.tripready.domain.travel.service;

import com.tripready.domain.travel.dto.TravelAlertCardResponse;
import com.tripready.domain.travel.entity.Country;
import com.tripready.domain.travel.repository.CountryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TravelAlertService {

    private static final String CONSULAR_CALL_CENTER = "외교부 영사콜센터: +82-2-3210-0404";

    private final CountryRepository countryRepository;

    @Transactional(readOnly = true)
    public TravelAlertCardResponse getTravelAlertInfo(String countryCode) {
        Country country = countryRepository.findByCountryCodeIgnoreCase(countryCode)
                .orElseThrow(() -> new IllegalArgumentException("등록되지 않은 국가 코드입니다: " + countryCode));

        String level = (country.getTravelAlertLevel() != null && !country.getTravelAlertLevel().isBlank())
                ? country.getTravelAlertLevel()
                : "경보 없음";

        String remark = (country.getTravelAlertRemark() != null && !country.getTravelAlertRemark().isBlank())
                ? country.getTravelAlertRemark()
                : "전 지역 안전";

        boolean safe = "경보 없음".equals(level);

        String alertBadgeText = safe
                ? "여행경보: 안전 (경보 없음)"
                : "여행경보: " + level;

        String alertHeadline = level + " (" + remark + ")";

        String embassyContact = (country.getEmbassyContact() != null && !country.getEmbassyContact().isBlank())
                ? country.getEmbassyContact()
                : "현지 대한민국 대사관/총영사관 연락처 확인 권장";

        return new TravelAlertCardResponse(
                country.getCountryCode(),
                country.getCountryName(),
                safe,
                alertBadgeText,
                alertHeadline,
                level,
                remark,
                embassyContact,
                CONSULAR_CALL_CENTER,
                country.getDangMapUrl(),
                country.getUpdatedAt()
        );
    }
}