package com.tripready.domain.notice.service;

import com.tripready.domain.notice.dto.NoticeForm;
import com.tripready.domain.notice.entity.Notice;
import com.tripready.domain.notice.repository.NoticeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NoticeService {

    /** 고정 공지 먼저, 그다음 최신순 */
    private static final Sort LIST_SORT = Sort.by(Sort.Order.desc("pinned"), Sort.Order.desc("id"));

    private final NoticeRepository noticeRepository;

    public Page<Notice> getList(String keyword, int page, int size) {
        String k = keyword == null ? "" : keyword.trim();
        return noticeRepository.findByTitleContaining(k, PageRequest.of(Math.max(page, 0), size, LIST_SORT));
    }

    /** 상세 보기 (조회수 +1). 없으면 빈 값 */
    @Transactional
    public Optional<Notice> read(Long id) {
        Optional<Notice> notice = noticeRepository.findById(id);
        notice.ifPresent(Notice::increaseViewCount);
        return notice;
    }

    /** 수정 화면용 조회 (조회수 변화 없음) */
    public Optional<Notice> find(Long id) {
        return noticeRepository.findById(id);
    }

    @Transactional
    public Long create(NoticeForm form) {
        Notice notice = Notice.builder()
                .category(form.getCategory())
                .title(form.getTitle().trim())
                .content(form.getContent().trim())
                .pinned(form.isPinned())
                .build();
        return noticeRepository.save(notice).getId();
    }

    /** 수정 성공 시 true, 글이 없으면 false */
    @Transactional
    public boolean update(Long id, NoticeForm form) {
        return noticeRepository.findById(id)
                .map(n -> {
                    n.update(form.getCategory(), form.getTitle().trim(), form.getContent().trim(), form.isPinned());
                    return true;
                })
                .orElse(false);
    }

    @Transactional
    public void delete(Long id) {
        noticeRepository.findById(id).ifPresent(noticeRepository::delete);
    }
}
