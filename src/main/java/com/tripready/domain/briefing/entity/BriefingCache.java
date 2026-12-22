package com.tripready.domain.briefing.entity;

import com.tripready.domain.travel.entity.City;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "briefing_caches")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BriefingCache {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "city_id", nullable = false)
    private City city;

    @Enumerated(EnumType.STRING)
    @Column(name = "stay_category", nullable = false, length = 10)
    private StayCategory stayCategory;

    @Column(name = "precautions_json", columnDefinition = "TEXT")
    private String precautionsJson;      // {"tags":[...], "precautions":[...]}

    @Column(name = "alternatives_json", columnDefinition = "TEXT")
    private String alternativesJson;     // [3, 7]

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    public BriefingCache(City city, StayCategory stayCategory,
                         String precautionsJson, String alternativesJson) {
        this.city = city;
        this.stayCategory = stayCategory;
        this.precautionsJson = precautionsJson;
        this.alternativesJson = alternativesJson;
        this.createdAt = LocalDateTime.now();
    }
}