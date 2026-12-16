package com.tripready.global.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * 로그인·권한 설정.
 * - 로그인 필요: /mypage/**, 북마크·체크리스트 API
 * - 관리자만: /admin/**
 * - 나머지(메인, 결과, 공지 열람 등)는 누구나 접근
 * 새로 보호할 주소가 생기면 아래 목록에 추가해 주세요.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/admin/**", "/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/mypage/**", "/api/bookmarks/**", "/api/checklists/**").authenticated()
                        .anyRequest().permitAll()
                )
                .formLogin(form -> form
                        .loginPage("/login")              // 우리 로그인 화면 사용
                        .loginProcessingUrl("/login")     // 로그인 폼은 POST /login 으로 전송
                        .usernameParameter("email")       // 아이디 칸 name="email"
                        .passwordParameter("password")
                        .defaultSuccessUrl("/")           // 원래 가려던 페이지가 있으면 그쪽으로 이동
                        .failureUrl("/login?error")
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")             // POST /logout
                        .logoutSuccessUrl("/")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                );
        // CSRF 보호는 켜 둡니다. th:action 을 쓴 폼에는 토큰이 자동으로 들어갑니다.
        // JS fetch 로 POST/PUT/DELETE 할 때는 <meta name="_csrf"> 값을 헤더에 넣어 주세요.
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
