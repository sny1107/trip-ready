package com.tripready.domain.member.service;

import com.tripready.domain.member.entity.Role;
import com.tripready.domain.member.entity.User;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 로그인한 사용자 정보 (세션에 저장됨).
 * 화면에서:  <span sec:authentication="principal.nickname"></span>
 *           <img th:src="${#authentication.principal.profileImage}">
 * 컨트롤러에서: @AuthenticationPrincipal LoginUser loginUser → loginUser.getId()
 * 이메일 로그인과 소셜 로그인(구글·네이버·카카오) 모두 이 타입으로 들어옵니다.
 */
@Getter
public class LoginUser implements UserDetails, OAuth2User {

    private final Long id;
    private final String email;
    private final String password;
    private final String nickname;
    private final String profileImage;
    private final Role role;
    private final boolean enabled;

    public LoginUser(User user) {
        this.id = user.getId();
        this.email = user.getEmail();
        this.password = user.getPassword();
        this.nickname = user.getNickname();
        this.profileImage = user.getProfileImageOrDefault();
        this.role = user.getRole();
        this.enabled = user.isEnabled();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(role.authority()));
    }

    @Override
    public String getUsername() {
        return email;
    }

    /** OAuth2User: 소셜 로그인 원본 정보는 쓰지 않으므로 회원 번호만 담아 둡니다. */
    @Override
    public Map<String, Object> getAttributes() {
        return Map.of("id", id);
    }

    /** OAuth2User: 로그인 사용자 이름 = 이메일 */
    @Override
    public String getName() {
        return email;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}
