package com.tripready.domain.member.service;

import com.tripready.domain.member.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

/**
 * 소셜 로그인이 끝나면 스프링이 호출합니다.
 * 구글·네이버·카카오에서 회원 정보를 받아 → 우리 회원으로 가입/로그인 → LoginUser 로 돌려줌
 */
@Service
@RequiredArgsConstructor
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    /** 로그인 화면에서 /login?social_error=email_taken 으로 안내 문구를 고르는 데 씀 */
    public static final String EMAIL_TAKEN = "email_taken";

    /** 관리자에게 제재된 계정 → /login?social_error=account_disabled */
    public static final String ACCOUNT_DISABLED = "account_disabled";   // ← 추가

    private final SocialMemberService socialMemberService;

    @Override
    public OAuth2User loadUser(OAuth2UserRequest request) throws OAuth2AuthenticationException {
        OAuth2User oauthUser = super.loadUser(request);   // 구글·네이버·카카오에 회원 정보 요청
        String registrationId = request.getClientRegistration().getRegistrationId();
        OAuthAttributes attr = OAuthAttributes.of(registrationId, oauthUser.getAttributes());

        User user;
        try {
            user = socialMemberService.loginOrJoin(attr);
        } catch (SocialMemberService.EmailAlreadyUsedException e) {
            throw new OAuth2AuthenticationException(new OAuth2Error(EMAIL_TAKEN), e.getMessage());
        }

        // ← 추가: 소셜 로그인은 스프링의 enabled 자동 검사를 거치지 않으므로 직접 막음
        if (!user.isEnabled()) {
            throw new OAuth2AuthenticationException(
                    new OAuth2Error(ACCOUNT_DISABLED), "관리자에 의해 이용이 제한된 계정입니다.");
        }
        return new LoginUser(user);
    }
}