package com.tripready.domain.travel.service;

import com.tripready.domain.travel.dto.VisaEntryCardResponse;
import com.tripready.domain.travel.entity.Country;
import com.tripready.domain.travel.repository.CountryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class VisaEntryService {

    private final CountryRepository countryRepository;

    @Transactional(readOnly = true)
    public VisaEntryCardResponse getVisaAndEntryInfo(String countryCode, int stayDays) {
        if (stayDays < 1) {
            throw new IllegalArgumentException("체류 기간은 1일 이상이어야 합니다.");
        }

        Country country = countryRepository.findByCountryCodeIgnoreCase(countryCode)
                .orElseThrow(() -> new IllegalArgumentException("등록되지 않은 국가 코드입니다: " + countryCode));

        int maxVisaFreeDays = country.getVisaFreeDays() != null ? country.getVisaFreeDays() : 0;
        int passportMonths = country.getPassportValidityMonths() != null ? country.getPassportValidityMonths() : 6;

        boolean visaRequired;
        String visaBadgeText;
        String visaHeadline;
        String visaDetail;

        String rawSummary = (country.getVisaSummary() != null && !country.getVisaSummary().isBlank())
                ? country.getVisaSummary()
                : "일반여권 입국 규정을 확인해 주세요.";

        if (maxVisaFreeDays > 0 && stayDays <= maxVisaFreeDays) {
            visaRequired = false;
            visaBadgeText = "무비자 가능 (최대 " + maxVisaFreeDays + "일)";
            visaHeadline = "무비자 입국 가능 (최대 " + maxVisaFreeDays + "일)";
            visaDetail = stayDays + "일 일정은 비자 불필요 · " + rawSummary;
        } else if (maxVisaFreeDays > 0) {
            visaRequired = true;
            visaBadgeText = "비자 발급 필요 (무비자 " + maxVisaFreeDays + "일 초과)";
            visaHeadline = "사전 비자 발급 필요 (무비자 최대 " + maxVisaFreeDays + "일)";
            visaDetail = stayDays + "일 일정은 무비자 기간을 초과하여 사전 비자(또는 E-Visa) 발급 필요 · " + rawSummary;
        } else {
            visaRequired = true;
            visaBadgeText = "사전 비자 필수";
            visaHeadline = "입국 전 비자 발급 필수";
            visaDetail = "일반여권 무비자 입국 불가 국가입니다 · " + rawSummary;
        }

        String passportBadgeText = "여권 유효기간 " + passportMonths + "개월 이상 필수";

        String entryHeadline = (country.getEntryRequirements() != null && !country.getEntryRequirements().isBlank())
                ? country.getEntryRequirements()
                : "사전 전자입국신고 및 현지 입국 서류 확인 권장";

        String entryDetail = "여권 유효기간 " + passportMonths + "개월 이상 권장 · 왕복 또는 제3국행 항공권 소지 필수";

        return new VisaEntryCardResponse(
                country.getCountryCode(),
                country.getCountryName(),
                stayDays,
                visaRequired,
                visaBadgeText,
                passportBadgeText,
                visaHeadline,
                visaDetail,
                entryHeadline,
                entryDetail,
                country.getUpdatedAt()
        );
    }
}