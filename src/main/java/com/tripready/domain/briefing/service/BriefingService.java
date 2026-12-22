package com.tripready.domain.briefing.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tripready.domain.briefing.client.GeminiClient;
import com.tripready.domain.briefing.dto.AlternativeCityDto;
import com.tripready.domain.briefing.dto.BriefingResponse;
import com.tripready.domain.briefing.dto.GeminiBriefingResult;
import com.tripready.domain.briefing.entity.BriefingCache;
import com.tripready.domain.briefing.entity.StayCategory;
import com.tripready.domain.briefing.repository.BriefingCacheRepository;
import com.tripready.domain.travel.entity.City;
import com.tripready.domain.travel.entity.Country;
import com.tripready.domain.travel.repository.CityRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BriefingService {

    private static final int MAX_ALTERNATIVES = 2;

    private final GeminiClient geminiClient;
    private final BriefingCacheRepository briefingCacheRepository;
    private final CityRepository cityRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public BriefingResponse getBriefing(Long cityId, int days) {
        StayCategory category = StayCategory.from(days);

        // ① 캐시가 있으면 AI 호출 없이 바로 반환
        Optional<BriefingCache> cached =
                briefingCacheRepository.findFirstByCity_IdAndStayCategoryOrderByIdDesc(cityId, category);
        if (cached.isPresent()) {
            return toResponse(cached.get());
        }

        // ② 도시와 대체 여행지 후보 조회
        City city = cityRepository.findById(cityId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 도시입니다. cityId=" + cityId));
        List<City> candidates = cityRepository.findAll().stream()
                .filter(c -> !c.getId().equals(cityId))
                .toList();

        try {
            // ③ Gemini 호출 → JSON 파싱
            String raw = geminiClient.generateJson(buildPrompt(city, days, candidates));
            GeminiBriefingResult result = objectMapper.readValue(raw, GeminiBriefingResult.class);

            if (result.precautions() == null || result.precautions().isEmpty()) {
                throw new IllegalStateException("AI 응답에 유의사항이 없음");
            }

            // ④ AI가 고른 대체 여행지 ID 검증 (우리 DB 후보에 있는 것만)
            Set<Long> validIds = candidates.stream().map(City::getId).collect(Collectors.toSet());
            List<Long> altIds = Optional.ofNullable(result.alternativeCityIds()).orElse(List.of()).stream()
                    .filter(validIds::contains)
                    .distinct()
                    .limit(MAX_ALTERNATIVES)
                    .toList();

            // ⑤ DB 캐시 저장
            List<String> tags = Optional.ofNullable(result.tags()).orElse(List.of());
            String precautionsJson = objectMapper.writeValueAsString(
                    new GeminiBriefingResult(tags, result.precautions(), null));
            String alternativesJson = objectMapper.writeValueAsString(altIds);

            BriefingCache saved = briefingCacheRepository.save(
                    new BriefingCache(city, category, precautionsJson, alternativesJson));
            return toResponse(saved);

        } catch (Exception e) {
            // 실패한 결과는 캐시하지 않음 → 다음 요청 때 다시 시도
            log.warn("Gemini 브리핑 생성 실패 cityId={}, days={} : {}", cityId, days, e.getMessage());
            return fallback();
        }
    }

    /** 관리자 [AI 브리핑 캐시 삭제] 버튼용 */
    @Transactional
    public void clearCache() {
        briefingCacheRepository.deleteAllInBatch();
    }

    // ---------------- 내부 메서드 ----------------

    private String buildPrompt(City city, int days, List<City> candidates) {
        Country country = city.getCountry();

        String candidateText = candidates.stream()
                .map(c -> c.getId() + ":" + c.getCountry().getCountryName() + " " + c.getCityName()
                        + "(" + nvl(c.getCityTags()) + ")")
                .collect(Collectors.joining(", "));

        return """
            너는 대한민국 일반여권 소지자를 위한 해외여행 안전 브리핑 작성자야.

            [여행 조건]
            - 여행지: %s %s
            - 체류 기간: %d일 (한국 출발)
            - 도착 공항: %s

            [우리 DB의 외교부 정보 - 반드시 이 내용을 근거로 작성]
            - 여행경보 단계: %s
            - 경보 비고: %s
            - 무비자 체류 가능 일수: %s
            - 도시 특징 태그: %s

            [작성 규칙]
            1. 아래 JSON 형식으로만 답해. 다른 말은 쓰지 마.
            2. precautions는 정확히 4개. 교통/공항이동/안전·긴급/결제·환전 관점으로 하나씩.
            3. title은 20자 이내, desc는 60자 이내 한국어.
            4. 가격·운행시간·전화번호처럼 확실하지 않은 수치는 쓰지 마.
            5. alternativeCityIds는 아래 [대체 후보]의 숫자 ID 중에서만 비슷한 분위기의 도시 2개를 골라.

            {
              "tags": ["#교통·패스", "#공항이동", "#안전·긴급", "#결제·환전"],
              "precautions": [{"icon": "이모지 1개", "title": "제목", "desc": "설명"}],
              "alternativeCityIds": [숫자, 숫자]
            }

            [대체 후보]
            %s
            """.formatted(
                country.getCountryName(), city.getCityName(), days, city.getMainAirportName(),
                nvl(country.getTravelAlertLevel()), nvl(country.getTravelAlertRemark()),
                country.getVisaFreeDays() == null ? "정보 없음" : country.getVisaFreeDays() + "일",
                nvl(city.getCityTags()),
                candidateText);
    }

    private BriefingResponse toResponse(BriefingCache cache) {
        try {
            GeminiBriefingResult p = objectMapper.readValue(cache.getPrecautionsJson(), GeminiBriefingResult.class);
            List<Long> ids = objectMapper.readValue(cache.getAlternativesJson(), new TypeReference<List<Long>>() {});

            List<AlternativeCityDto> alternatives = cityRepository.findAllById(ids).stream()
                    .map(c -> new AlternativeCityDto(
                            c.getId(),
                            c.getCityName(),
                            c.getCountry().getCountryName(),
                            c.getCountry().getCountryCode()))   // ← 추가
                    .toList();

            return new BriefingResponse(p.tags(), p.precautions(), alternatives, true);
        } catch (Exception e) {
            log.warn("브리핑 캐시 JSON 변환 실패 cacheId={}", cache.getId());
            return fallback();
        }
    }

    private BriefingResponse fallback() {
        return new BriefingResponse(
                List.of("#안전·긴급"),
                List.of(new BriefingResponse.Precaution("⚠️", "최신 안전 정보 확인",
                        "출국 전 외교부 해외안전여행 사이트에서 최신 정보를 확인하세요")),
                List.of(),
                false);
    }

    private String nvl(String value) {
        return (value == null || value.isBlank()) ? "정보 없음" : value;
    }
}