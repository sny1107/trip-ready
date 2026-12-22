package com.tripready.domain.mofa.service;

import com.tripready.domain.mofa.client.MofaEntryClient;
import com.tripready.domain.mofa.dto.MofaVisaApiResponse;
import com.tripready.domain.mofa.dto.MofaVisaApiResponse.VisaItem;
import com.tripready.domain.travel.entity.Country;
import com.tripready.domain.travel.repository.CountryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

//
//역할:API의 gnrl_pspt_visa_cn(예: "90일", "45일", "X")에서 무비자 가능 일수(정수)를 자동 추출합니다.
//가나(GH)처럼 값이 "X"이거나 비어 있으면 0(무비자 불가)으로 저장합니다.
//DB에 이미 존재하는 국가는 업데이트하고, 없으면 새로 저장(Upsert)합니다.


@Slf4j
@Service
@RequiredArgsConstructor
public class MofaVisaSyncService {

    private final MofaEntryClient mofaEntryClient;
    private final CountryRepository countryRepository;

    private static final Pattern DAYS_PATTERN = Pattern.compile("(\\d+)\\s*일");
    private static final Pattern MONTHS_PATTERN = Pattern.compile("(\\d+)\\s*개월");

    // 우리 서비스 대상 국가 코드 (필요한 국가 코드를 추가·수정하세요)
    private static final Set<String> TARGET_COUNTRY_CODES = Set.of(
            "JP", "VN", "TH", "TW", "HK", "SG", "PH", "ID",
            "US", "GB", "FR", "IT", "ES", "CH", "AU", "CN", "CA"
    );

    /**
     * 외교부 API에서 전체 목록을 1회 조회해 대상 국가들의 비자 정보를 countries 테이블에 저장/갱신
     */
    @Transactional
    public int syncTargetCountries() {
        MofaVisaApiResponse response = mofaEntryClient.fetchAllVisaRequirements();
        if (response == null || !response.isSuccess()) {
            log.warn("[외교부 동기화 실패] API 응답이 정상이 아닙니다.");
            return 0;
        }

        List<VisaItem> items = response.extractItems();
        int syncedCount = 0;

        for (VisaItem item : items) {
            if (item.countryIsoAlp2() == null) {
                continue;
            }
            String isoCode = item.countryIsoAlp2().trim().toUpperCase();
            if (!TARGET_COUNTRY_CODES.contains(isoCode)) {
                continue;
            }

            upsertCountry(isoCode, item);
            syncedCount++;
        }

        log.info("[외교부 입국허가요건 동기화 완료] 총 {}개국 반영", syncedCount);
        return syncedCount;
    }

    /**
     * 특정 국가 1건만 테스트 동기화 (예: JP, VN, GH)
     */
    @Transactional
    public boolean syncSingleCountry(String countryIsoCode) {
        MofaVisaApiResponse response = mofaEntryClient.fetchByCountryIso(countryIsoCode);
        if (response == null || !response.isSuccess()) {
            return false;
        }

        List<VisaItem> items = response.extractItems();
        if (items.isEmpty()) {
            return false;
        }

        VisaItem item = items.get(0);
        String isoCode = item.countryIsoAlp2() != null
                ? item.countryIsoAlp2().trim().toUpperCase()
                : countryIsoCode.toUpperCase();

        upsertCountry(isoCode, item);
        return true;
    }

    private void upsertCountry(String isoCode, VisaItem item) {
        int visaFreeDays = parseVisaFreeDays(item.gnrlPsptVisaCn());
        String summary = buildVisaSummary(item, visaFreeDays);

        countryRepository.findByCountryCodeIgnoreCase(isoCode).ifPresentOrElse(
                existing -> existing.updateVisaInfo(
                        item.countryNm(),
                        item.countryEngNm(),
                        visaFreeDays,
                        summary,
                        item.remark()
                ),
                () -> countryRepository.save(Country.builder()
                        .countryCode(isoCode)
                        .countryName(item.countryNm())
                        .countryEngName(item.countryEngNm())
                        .visaFreeDays(visaFreeDays)
                        .visaSummary(summary)
                        .entryRequirements(item.remark())
                        .passportValidityMonths(6)
                        .updatedAt(LocalDateTime.now())
                        .build())
        );
    }

    /**
     * "90일", "45일", "3개월" 등에서 무비자 일수 추출 / "X"나 비자 필요 문구는 0 반환
     */
    private int parseVisaFreeDays(String content) {
        if (content == null || content.isBlank()) {
            return 0;
        }
        String trimmed = content.trim();
        if (trimmed.equalsIgnoreCase("X") || trimmed.contains("불가") || trimmed.contains("사증 필요")) {
            return 0;
        }

        Matcher daysMatcher = DAYS_PATTERN.matcher(trimmed);
        if (daysMatcher.find()) {
            return Integer.parseInt(daysMatcher.group(1));
        }

        Matcher monthsMatcher = MONTHS_PATTERN.matcher(trimmed);
        if (monthsMatcher.find()) {
            return Integer.parseInt(monthsMatcher.group(1)) * 30;
        }

        return 0;
    }

    private String buildVisaSummary(VisaItem item, int visaFreeDays) {
        StringBuilder sb = new StringBuilder();
        if (visaFreeDays > 0) {
            sb.append("일반여권 기준 ").append(item.gnrlPsptVisaCn().trim());
        } else {
            sb.append("일반여권 사전 비자 확인 필요");
        }

        if (item.nvisaEntryEvdcCn() != null && !item.nvisaEntryEvdcCn().isBlank()) {
            sb.append(" (근거: ").append(item.nvisaEntryEvdcCn().trim()).append(")");
        }
        return sb.toString();
    }
}