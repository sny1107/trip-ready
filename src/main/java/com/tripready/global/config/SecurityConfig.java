package com.tripready.global.config;

import com.tripready.domain.admin.service.AdminLoginSuccessHandler;
import com.tripready.domain.member.service.CustomOAuth2UserService;
import com.tripready.domain.member.service.CustomUserDetailsService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * 로그인·권한 설정.
 * - 로그인 필요: /mypage/**, 북마크·체크리스트 API, 여행 정보 조회 API(/api/travel/info, alert, visa), AI 브리핑 API(/api/briefing), 공지사항(/notice)
 *   (메인 화면과 국가·도시 목록 API 는 로그인 없이 사용 가능)
 * - 관리자만: /admin/**, /api/admin/**, /api/mofa/** (외교부 데이터 수동 동기화)
 * - 나머지(메인, 국가·도시 목록 등)는 누구나 접근
 * 새로 보호할 주소가 생기면 아래 목록에 추가해 주세요.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final HttpStatusEntryPoint API_ENTRY_POINT = new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED);
    private static final LoginUrlAuthenticationEntryPoint PAGE_ENTRY_POINT = new LoginUrlAuthenticationEntryPoint("/login");

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   CustomUserDetailsService userDetailsService,
                                                   CustomOAuth2UserService oauth2UserService,
                                                   AdminLoginSuccessHandler adminLoginSuccessHandler,
                                                   @Value("${app.remember-me.key:trip-ready-remember-me}") String rememberMeKey)
            throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        // 관리자 전용 (외교부 데이터 수동 동기화 포함: 외부 API 호출 + DB 변경)
                        .requestMatchers("/admin/**", "/api/admin/**", "/api/mofa/**").hasRole("ADMIN")
                        .requestMatchers("/mypage/**", "/api/bookmarks/**", "/api/checklists/**").authenticated()
                        // 메인 화면의 [여행 정보 조회] 결과는 로그인한 사람만
                        .requestMatchers("/api/travel/info", "/api/travel/alert", "/api/travel/visa").authenticated()
                        // AI 브리핑 · 대체 여행지 추천 (Gemini 사용량 보호)
                        .requestMatchers("/api/briefing", "/api/briefing/**").authenticated()
                        // 공지사항은 로그인한 회원만 열람 (비로그인 → /login, 로그인 후 원래 보던 공지로 돌아옴)
                        .requestMatchers("/notice", "/notice/**").authenticated()
                        .anyRequest().permitAll()
                )
                // 로그인 안 한 상태로 /api/** 를 부르면 로그인 화면(HTML) 대신 401 을 돌려줌
                // → 화면 JS 가 401 을 받으면 /login 으로 이동
                // 그 밖의 주소(/mypage 등)는 지금처럼 /login 화면으로 이동
                .exceptionHandling(ex -> ex.authenticationEntryPoint((request, response, authException) -> {
                    if (request.getRequestURI().startsWith(request.getContextPath() + "/api/")) {
                        API_ENTRY_POINT.commence(request, response, authException);
                    } else {
                        PAGE_ENTRY_POINT.commence(request, response, authException);
                    }
                }))
                .formLogin(form -> form
                        .loginPage("/login")              // 우리 로그인 화면 사용
                        .loginProcessingUrl("/login")     // 로그인 폼은 POST /login 으로 전송
                        .usernameParameter("email")       // 아이디 칸 name="email"
                        .passwordParameter("password")
                        .successHandler(adminLoginSuccessHandler) // 관리자는 /admin, 일반 회원은 / 이동
                        .failureUrl("/login?error")
                        .permitAll()
                )
                // 소셜 로그인 (구글·네이버·카카오): 버튼 주소 /oauth2/authorization/{google|naver|kakao}
                .oauth2Login(oauth -> oauth
                        .loginPage("/login")
                        .userInfoEndpoint(info -> info.userService(oauth2UserService))
                        .successHandler(adminLoginSuccessHandler)
                        .failureHandler((request, response, exception) -> {
                            String code = exception instanceof OAuth2AuthenticationException e
                                    ? e.getError().getErrorCode() : "failed";
                            response.sendRedirect(request.getContextPath() + "/login?social_error="
                                    + URLEncoder.encode(code, StandardCharsets.UTF_8));
                        })
                )
                // 로그인 상태 유지: 로그인 폼의 체크박스 name="remember-me" 가 체크되면 14일 동안 자동 로그인
                // (비밀번호를 바꾸면 기존 자동 로그인은 풀립니다)
                .rememberMe(remember -> remember
                        .key(rememberMeKey)
                        .rememberMeParameter("remember-me")
                        .rememberMeCookieName("remember-me")
                        .tokenValiditySeconds(60 * 60 * 24 * 14)
                        .userDetailsService(userDetailsService)
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")             // POST /logout
                        .logoutSuccessUrl("/")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID", "remember-me")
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