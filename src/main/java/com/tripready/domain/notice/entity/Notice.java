package com.tripready.domain.notice.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/** notices 테이블: 관리자가 작성하고 누구나 읽는 공지사항 */
@Entity
@Table(name = "notices")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Notice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NoticeCategory category;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    /** true 면 목록 맨 위에 고정 */
    @Column(nullable = false)
    private boolean pinned;

    @Column(name = "view_count", nullable = false)
    private int viewCount;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Builder
    private Notice(NoticeCategory category, String title, String content, boolean pinned) {
        this.category = category;
        this.title = title;
        this.content = content;
        this.pinned = pinned;
        this.viewCount = 0;
    }

    public void update(NoticeCategory category, String title, String content, boolean pinned) {
        this.category = category;
        this.title = title;
        this.content = content;
        this.pinned = pinned;
    }

    public void increaseViewCount() {
        this.viewCount++;
    }

    /** 작성 후 수정된 적이 있는지 (상세 화면에 '수정됨' 표시용) */
    public boolean isEdited() {
        return updatedAt != null && createdAt != null
                && updatedAt.isAfter(createdAt.plusSeconds(1));
    }
}
