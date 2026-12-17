package com.tripready.domain.briefing.repository;

import com.tripready.domain.briefing.entity.BriefingCache;
import com.tripready.domain.briefing.entity.StayCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BriefingCacheRepository extends JpaRepository<BriefingCache, Long> {

    Optional<BriefingCache> findFirstByCity_IdAndStayCategoryOrderByIdDesc(Long cityId, StayCategory stayCategory);
}