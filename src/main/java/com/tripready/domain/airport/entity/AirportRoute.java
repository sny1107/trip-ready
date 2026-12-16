package com.tripready.domain.airport.entity;

import com.tripready.domain.travel.entity.City;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

// 취항 공항 및 비행시간 도메인 (domain/airport/)

@Entity
@Table(
        name = "airport_routes",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_airport_route",
                columnNames = {"city_id", "dep_airport_code", "arr_airport_code"}
        )
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class AirportRoute {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "city_id", nullable = false)
    private City city;

    @Column(name = "dep_airport_code", nullable = false, length = 10)
    private String depAirportCode;            // 국내 출발 공항 코드 (ICN, GMP, PUS, CJJ, TAE, CJU)

    @Column(name = "dep_airport_name", nullable = false, length = 50)
    private String depAirportName;            // 국내 출발 공항명 (인천, 김포, 김해, 청주, 대구, 제주)

    @Column(name = "arr_airport_code", nullable = false, length = 10)
    private String arrAirportCode;            // 해외 도착 공항 코드 (KIX, NRT, HND 등)

    @Column(name = "is_direct", nullable = false)
    private boolean direct;                   // 직항 여부 (true: 직항, false: 경유)

    @Column(name = "avg_flight_minutes")
    private Integer avgFlightMinutes;         // 평균 비행시간(분) - API 미제공이므로 DB 마스터 관리

    @Column(name = "is_operating", nullable = false)
    private boolean operating;                // 실제 취항 확인 여부 (true인 노선만 화면 출력)

    @Column(name = "last_confirmed_at")
    private LocalDateTime lastConfirmedAt;    // API로 실제 운항이 마지막 확인된 시각

    public void markOperating(LocalDateTime confirmedAt) {
        this.operating = true;
        this.direct = true;
        this.lastConfirmedAt = confirmedAt;
    }
}