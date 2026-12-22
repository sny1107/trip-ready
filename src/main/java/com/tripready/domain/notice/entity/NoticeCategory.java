package com.tripready.domain.notice.entity;

/** 공지 분류 (목록의 말머리로 표시) */
public enum NoticeCategory {
    NOTICE("안내"),
    UPDATE("업데이트"),
    MAINTENANCE("점검");

    private final String label;

    NoticeCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
