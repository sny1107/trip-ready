package com.tripready.domain.travel.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "countries")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class Country {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "country_code", nullable = false, unique = true, length = 10)
    private String countryCode;               // ISO 2자리 코드 (예: JP, VN, TH)

    @Column(name = "country_name", nullable = false, length = 100)
    private String countryName;               // 한글 국가명 (예: 일본, 베트남)

    @Column(name = "country_eng_name", length = 150)
    private String countryEngName;            // 영문 국가명 (예: Japan)

    @Column(name = "currency_code", length = 10)
    private String currencyCode;              // 통화 코드 (예: JPY, VND)

    @Column(name = "visa_free_days")
    private Integer visaFreeDays;             // 무비자 최대 체류일수 (무비자 불가 시 0)

    @Column(name = "visa_summary", length = 1000)
    private String visaSummary;               // 비자 안내 요약 (API gnrl_pspt_visa_cn 등)

    @Column(name = "entry_requirements", length = 1500)
    private String entryRequirements;         // 필수 입국 서류 및 체크리스트 (Visit Japan Web 등)

    @Column(name = "passport_validity_months")
    private Integer passportValidityMonths;   // 권장 여권 잔여 유효기간 (기본 6개월)

    @Column(name = "travel_alert_level", length = 100)
    private String travelAlertLevel;          // 외교부 여행경보 단계 (추후 연동)

    @Column(name = "embassy_contact", length = 200)
    private String embassyContact;            // 대사관/영사관 연락처 (추후 연동)

    @Column(name = "language", length = 100)
    private String language;                  // 공용어

    @Column(name = "time_diff_hours")
    private Integer timeDiffHours;            // 한국 대비 시차

    @Column(name = "voltage", length = 100)
    private String voltage;                   // 전압/플러그

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // ▼ 여행지역 경보 관련 코드
    @Column(name = "travel_alert_remark", length = 500)
    private String travelAlertRemark;         // 경보 적용 지역/비고 (예: 전 지역 안전, 일부 지역 등)

    @Column(name = "dang_map_url", length = 500)
    private String dangMapUrl;                // 외교부 위험지도 이미지 URL (선택 표시용)

    /**
     * 외교부 입국허가요건 API 데이터로 비자 관련 필드만 최신화
     * (이미 관리자가 입력해 둔 entryRequirements가 있다면 덮어쓰지 않고 유지)
     */
    public void updateVisaInfo(String countryName, String countryEngName,
                               Integer visaFreeDays, String visaSummary, String remark) {
        if (countryName != null && !countryName.isBlank()) {
            this.countryName = countryName;
        }
        if (countryEngName != null && !countryEngName.isBlank()) {
            this.countryEngName = countryEngName;
        }
        this.visaFreeDays = visaFreeDays;
        this.visaSummary = visaSummary;

        if ((this.entryRequirements == null || this.entryRequirements.isBlank())
                && remark != null && !remark.isBlank()) {
            this.entryRequirements = remark;
        }
        if (this.passportValidityMonths == null) {
            this.passportValidityMonths = 6;
        }
        this.updatedAt = LocalDateTime.now();
    }


    /**
     * 외교부 여행경보 API 데이터로 여행경보 관련 필드만 최신화
     */
    public void updateTravelAlert(String countryName, String countryEngName,
                                  String travelAlertLevel, String travelAlertRemark, String dangMapUrl) {
        if ((this.countryName == null || this.countryName.isBlank()) && countryName != null) {
            this.countryName = countryName;
        }
        if ((this.countryEngName == null || this.countryEngName.isBlank()) && countryEngName != null) {
            this.countryEngName = countryEngName;
        }
        this.travelAlertLevel = travelAlertLevel;
        this.travelAlertRemark = travelAlertRemark;
        this.dangMapUrl = dangMapUrl;
        this.updatedAt = LocalDateTime.now();
    }
}