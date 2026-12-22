package com.tripready.domain.briefing.entity;

public enum StayCategory {
    SHORT,  // 1~7일
    MID,    // 8~30일
    LONG;   // 31일 이상

    public static StayCategory from(int days) {
        if (days <= 7) return SHORT;
        if (days <= 30) return MID;
        return LONG;
    }
}