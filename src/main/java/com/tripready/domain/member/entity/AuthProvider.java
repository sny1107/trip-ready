package com.tripready.domain.member.entity;

/** 가입 방법. LOCAL = 이메일로 가입, 나머지 = 소셜 로그인 */
public enum AuthProvider {
    LOCAL("이메일"),
    GOOGLE("구글"),
    NAVER("네이버"),
    KAKAO("카카오");

    private final String label;

    AuthProvider(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** 스프링 설정의 registrationId(google, naver, kakao) → AuthProvider */
    public static AuthProvider fromRegistrationId(String registrationId) {
        return valueOf(registrationId.toUpperCase(java.util.Locale.ROOT));
    }
}
