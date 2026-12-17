package com.tripready.domain.notice.repository;

import com.tripready.domain.notice.entity.Notice;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NoticeRepository extends JpaRepository<Notice, Long> {

    /** 제목 검색 (정렬은 Pageable 로 전달: 고정 공지 → 최신순) */
    Page<Notice> findByTitleContaining(String keyword, Pageable pageable);
}
