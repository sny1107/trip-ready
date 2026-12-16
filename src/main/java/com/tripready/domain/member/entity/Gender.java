package com.tripready.domain.member.entity;

/** 성별 (회원가입 필수) */
public enum Gender {
    MALE("남"),
    FEMALE("여");

    private final String label;

    Gender(String label) {
        this.label = label;
    }

    /** 화면 표시용: ${gender.label} */
    public String getLabel() {
        return label;
    }
}
