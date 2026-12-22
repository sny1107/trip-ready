package com.tripready.domain.member.service;

import com.tripready.domain.member.entity.AuthProvider;

import java.util.Map;

/**
 * 구글·네이버·카카오가 보내 주는 회원 정보는 모양이 서로 달라서, 우리가 쓰는 4가지로 맞춥니다.
 * email 은 못 받을 수도 있어요 (특히 카카오, 앱 설정에 따라 다름) → null
 */
public record OAuthAttributes(AuthProvider provider, String providerId,
                              String email, String name, String profileImage) {

    public static OAuthAttributes of(String registrationId, Map<String, Object> attributes) {
        AuthProvider provider = AuthProvider.fromRegistrationId(registrationId);
        return switch (provider) {
            case GOOGLE -> google(attributes);
            case NAVER -> naver(attributes);
            case KAKAO -> kakao(attributes);
            case LOCAL -> throw new IllegalArgumentException("소셜 로그인 종류가 아닙니다: " + registrationId);
        };
    }

    /** 구글: { sub, email, name, picture } */
    private static OAuthAttributes google(Map<String, Object> a) {
        return new OAuthAttributes(AuthProvider.GOOGLE,
                str(a.get("sub")), str(a.get("email")), str(a.get("name")), str(a.get("picture")));
    }

    /** 네이버: { response: { id, email, nickname, name, profile_image } } */
    @SuppressWarnings("unchecked")
    private static OAuthAttributes naver(Map<String, Object> a) {
        Map<String, Object> r = (Map<String, Object>) a.getOrDefault("response", Map.of());
        String name = str(r.get("nickname")) != null ? str(r.get("nickname")) : str(r.get("name"));
        return new OAuthAttributes(AuthProvider.NAVER,
                str(r.get("id")), str(r.get("email")), name, str(r.get("profile_image")));
    }

    /** 카카오: { id, kakao_account: { email, profile: { nickname, profile_image_url } } } */
    @SuppressWarnings("unchecked")
    private static OAuthAttributes kakao(Map<String, Object> a) {
        Map<String, Object> account = (Map<String, Object>) a.getOrDefault("kakao_account", Map.of());
        Map<String, Object> profile = (Map<String, Object>) account.getOrDefault("profile", Map.of());
        return new OAuthAttributes(AuthProvider.KAKAO,
                str(a.get("id")), str(account.get("email")),
                str(profile.get("nickname")), str(profile.get("profile_image_url")));
    }

    private static String str(Object o) {
        if (o == null) {
            return null;
        }
        String s = String.valueOf(o).trim();
        return s.isEmpty() ? null : s;
    }
}
