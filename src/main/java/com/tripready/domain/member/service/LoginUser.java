package com.tripready.domain.member.service;

import com.tripready.domain.member.entity.Role;
import com.tripready.domain.member.entity.User;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * 로그인한 사용자 정보 (세션에 저장됨).
 * 화면에서:  <span sec:authentication="principal.nickname"></span>
 *           <img th:src="${#authentication.principal.profileImage}">
 * 컨트롤러에서: @AuthenticationPrincipal LoginUser loginUser → loginUser.getId()
 */
@Getter
public class LoginUser implements UserDetails {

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

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}
