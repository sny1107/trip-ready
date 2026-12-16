package com.tripready.domain.member;

import com.tripready.domain.member.dto.PasswordChangeRequest;
import com.tripready.domain.member.dto.WithdrawRequest;
import com.tripready.domain.member.entity.AuthProvider;
import com.tripready.domain.member.entity.User;
import com.tripready.domain.member.repository.UserRepository;
import com.tripready.domain.member.service.MemberService;
import com.tripready.domain.member.service.OAuthAttributes;
import com.tripready.domain.member.service.SocialMemberService;
import com.tripready.global.exception.CustomException;
import com.tripready.global.exception.ErrorCode;
import com.tripready.support.WebFlowTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 소셜 로그인 (구글·네이버·카카오).
 * 실제 구글·네이버·카카오 서버와의 왕복은 키가 있어야 해서, 그 앞뒤를 나눠서 확인합니다.
 */
class SocialLoginTest extends WebFlowTestSupport {

    @Autowired
    UserRepository userRepository;

    @Autowired
    SocialMemberService socialMemberService;

    @Autowired
    MemberService memberService;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        newBrowser();
    }

    // ---------- 버튼을 누르면 각 회사 로그인 화면으로 이동 ----------

    @Test
    void 소셜_버튼은_각_회사_로그인_화면으로_보낸다() throws Exception {
        assertThat(location(get("/oauth2/authorization/google"))).startsWith("https://accounts.google.com/");
        assertThat(location(get("/oauth2/authorization/naver"))).startsWith("https://nid.naver.com/oauth2.0/authorize");
        assertThat(location(get("/oauth2/authorization/kakao"))).startsWith("https://kauth.kakao.com/oauth/authorize");

        String loginPage = get("/login").body();
        assertThat(loginPage).contains("/oauth2/authorization/kakao")
                .contains("/oauth2/authorization/naver")
                .contains("/oauth2/authorization/google");
    }

    @Test
    void 이메일_중복_안내_문구() throws Exception {
        assertThat(get("/login?social_error=email_taken").body()).contains("이미 같은 이메일로 가입된 계정이 있어요");
        assertThat(get("/login?social_error=failed").body()).contains("소셜 로그인에 실패했어요");
    }

    // ---------- 회사마다 다른 회원 정보 모양 읽기 ----------

    @Test
    void 구글_네이버_카카오_정보_읽기() {
        OAuthAttributes google = OAuthAttributes.of("google", Map.of(
                "sub", "g-1", "email", "G@Gmail.com", "name", "구글사람", "picture", "https://img/g.png"));
        assertThat(google.provider()).isEqualTo(AuthProvider.GOOGLE);
        assertThat(google.providerId()).isEqualTo("g-1");
        assertThat(google.email()).isEqualTo("G@Gmail.com");
        assertThat(google.name()).isEqualTo("구글사람");

        OAuthAttributes naver = OAuthAttributes.of("naver", Map.of("response", Map.of(
                "id", "n-1", "email", "n@naver.com", "nickname", "네이버닉", "profile_image", "https://img/n.png")));
        assertThat(naver.provider()).isEqualTo(AuthProvider.NAVER);
        assertThat(naver.providerId()).isEqualTo("n-1");
        assertThat(naver.name()).isEqualTo("네이버닉");

        OAuthAttributes kakao = OAuthAttributes.of("kakao", Map.of(
                "id", 12345L,
                "kakao_account", Map.of("profile", Map.of("nickname", "카카오닉", "profile_image_url", "https://img/k.png"))));
        assertThat(kakao.provider()).isEqualTo(AuthProvider.KAKAO);
        assertThat(kakao.providerId()).isEqualTo("12345");
        assertThat(kakao.email()).isNull();   // 이메일 동의 항목이 없으면 이메일이 안 옴
        assertThat(kakao.profileImage()).isEqualTo("https://img/k.png");
    }

    // ---------- 가입·로그인 규칙 ----------

    @Test
    void 처음이면_자동_가입_두번째는_같은_회원() {
        OAuthAttributes attr = new OAuthAttributes(AuthProvider.GOOGLE, "g-100", "Me@Gmail.com", "구글회원", null);

        User first = socialMemberService.loginOrJoin(attr);
        assertThat(first.getEmail()).isEqualTo("me@gmail.com");
        assertThat(first.getNickname()).isEqualTo("구글회원");
        assertThat(first.getProviderOrLocal()).isEqualTo(AuthProvider.GOOGLE);
        assertThat(first.isSocial()).isTrue();
        assertThat(first.getTermsAgreedAt()).isNotNull();

        User second = socialMemberService.loginOrJoin(attr);
        assertThat(second.getId()).isEqualTo(first.getId());
        assertThat(userRepository.count()).isEqualTo(1);
    }

    @Test
    void 이메일을_못_받으면_임시_이메일() {
        User user = socialMemberService.loginOrJoin(
                new OAuthAttributes(AuthProvider.KAKAO, "777", null, "카카오", null));
        assertThat(user.getEmail()).isEqualTo("kakao_777@social.tripready");
    }

    @Test
    void 같은_이메일로_이미_가입했으면_막는다() throws Exception {
        signup("same@test.com", "abcd1234", "원래회원", null);

        assertThatThrownBy(() -> socialMemberService.loginOrJoin(
                new OAuthAttributes(AuthProvider.NAVER, "n-9", "same@test.com", "네이버", null)))
                .isInstanceOf(SocialMemberService.EmailAlreadyUsedException.class);
        assertThat(userRepository.count()).isEqualTo(1);
    }

    @Test
    void 닉네임이_겹치거나_규칙에_안_맞으면_자동으로_바꾼다() throws Exception {
        signup("taken@test.com", "abcd1234", "겹치는닉", null);

        User dup = socialMemberService.loginOrJoin(
                new OAuthAttributes(AuthProvider.GOOGLE, "g-1", "a@gmail.com", "겹치는닉", null));
        assertThat(dup.getNickname()).startsWith("겹치는닉").isNotEqualTo("겹치는닉")
                .matches("^[가-힣a-zA-Z0-9_]{2,12}$");

        User weird = socialMemberService.loginOrJoin(
                new OAuthAttributes(AuthProvider.GOOGLE, "g-2", "b@gmail.com", "!!", null));
        assertThat(weird.getNickname()).startsWith("여행자");

        User longName = socialMemberService.loginOrJoin(
                new OAuthAttributes(AuthProvider.GOOGLE, "g-3", "c@gmail.com", "John Smith Very Long Name", null));
        assertThat(longName.getNickname()).matches("^[가-힣a-zA-Z0-9_]{2,12}$");
    }

    // ---------- 소셜 회원의 마이페이지 규칙 ----------

    @Test
    void 소셜_회원은_비밀번호_변경_불가_탈퇴는_비밀번호_없이() {
        User user = socialMemberService.loginOrJoin(
                new OAuthAttributes(AuthProvider.KAKAO, "k-1", null, "카카오회원", null));

        PasswordChangeRequest change = new PasswordChangeRequest();
        change.setCurrentPassword("anything1");
        change.setNewPassword("newpass123");
        change.setNewPasswordConfirm("newpass123");
        assertThatThrownBy(() -> memberService.changePassword(user.getId(), change))
                .isInstanceOf(CustomException.class)
                .extracting(e -> ((CustomException) e).getErrorCode()).isEqualTo(ErrorCode.SOCIAL_NO_PASSWORD);

        WithdrawRequest withdraw = new WithdrawRequest();
        withdraw.setAgree(true);
        memberService.withdraw(user.getId(), withdraw);
        assertThat(userRepository.existsById(user.getId())).isFalse();
    }
}
