package com.tripready.domain.member.entity;

import java.util.Locale;

/**
 * 아이디·비밀번호 찾기용 보안 질문 목록.
 * 질문을 추가하려면 아래에 한 줄 추가하면 됩니다. (이미 쓰고 있는 항목의 이름은 바꾸지 마세요: DB에 저장된 값)
 */
public enum SecurityQuestion {
    TREASURE("나의 보물 1호는?"),
    CHILDHOOD_TOWN("어릴 때 살던 동네 이름은?"),
    FIRST_PET("처음 키운 반려동물 이름은?"),
    ELEMENTARY_SCHOOL("졸업한 초등학교 이름은?"),
    FAVORITE_TEACHER("가장 기억에 남는 선생님 성함은?"),
    CHILDHOOD_FRIEND("가장 친한 어릴 적 친구 이름은?"),
    MOTHER_HOMETOWN("어머니의 고향은?"),
    FATHER_HOMETOWN("아버지의 고향은?"),
    FAVORITE_FOOD("가장 좋아하는 음식은?"),
    MEMORABLE_TRIP("가장 기억에 남는 여행지는?"),
    FIRST_ABROAD_CITY("처음 가 본 해외 도시는?"),
    FAVORITE_MOVIE("인생 영화 제목은?"),
    FAVORITE_IDOL("내가 제일 좋아하는 아이돌은?");

    private final String label;

    SecurityQuestion(String label) {
        this.label = label;
    }

    /** 화면 표시용: ${q.label} */
    public String getLabel() {
        return label;
    }

    /** 답 비교용: 띄어쓰기를 모두 빼고 소문자로 ("황금 열쇠" = "황금열쇠", "BTS" = "bts") */
    public static String normalizeAnswer(String answer) {
        return answer == null ? "" : answer.replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
    }
}
