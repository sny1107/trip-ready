package com.tripready.domain.member.entity;

/** DB에는 USER / ADMIN 으로 저장되고, Spring Security 에서는 ROLE_USER / ROLE_ADMIN 으로 쓰입니다. */
public enum Role {
    USER, ADMIN;

    public String authority() {
        return "ROLE_" + name();
    }
}
