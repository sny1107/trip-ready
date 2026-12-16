package com.tripready.domain.travel.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "cities")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class City {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "country_id", nullable = false)
    private Country country;

    @Column(name = "city_name", nullable = false, length = 100)
    private String cityName;                  // 한글 도시명 (예: 오사카)

    @Column(name = "main_airport_code", nullable = false, length = 10)
    private String mainAirportCode;           // 대표 도착 공항 IATA 코드 (예: KIX)

    @Column(name = "main_airport_name", nullable = false, length = 100)
    private String mainAirportName;           // 대표 도착 공항명 (예: 간사이 국제공항)

    @Column(name = "city_tags", length = 255)
    private String cityTags;                  // 도시 특성 태그 (추후 AI 브리핑·대체지 추천용)

    @Column(name = "consulate_contact", length = 200)
    private String consulateContact;          // 관할 총영사관 연락처 (없으면 국가 대사관 사용)
}