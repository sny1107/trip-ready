package com.tripready.domain.member;

import com.tripready.domain.member.entity.User;
import com.tripready.domain.member.repository.UserRepository;
import com.tripready.support.WebFlowTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.net.http.HttpResponse;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** 마이페이지: 프로필 수정, 사진 변경·삭제, 비밀번호 변경, 회원 탈퇴 */
class MyPageFlowTest extends WebFlowTestSupport {

    @Autowired
    UserRepository userRepository;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        newBrowser();
    }

    private void signupAndLogin(String email, String nickname, Upload photo) throws Exception {
        signup(email, "abcd1234", nickname, photo);
        HttpResponse<String> login = login(email, "abcd1234");
        assertThat(location(login)).doesNotContain("error");
    }

    private HttpResponse<String> updateProfile(String nickname, boolean removeImage, Upload photo) throws Exception {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("nickname", nickname);
        if (removeImage) {
            fields.put("removeImage", "true");
        }
        return multipart("/mypage/profile", "/mypage/profile", fields, "profileImage", photo);
    }

    @Test
    void 마이페이지_내_정보_보기() throws Exception {
        signupAndLogin("me@test.com", "마이닉", null);

        HttpResponse<String> mypage = get("/mypage");
        assertThat(location(mypage)).endsWith("/mypage/profile");

        String html = get("/mypage/profile").body();
        assertThat(html).contains("me@test.com").contains("마이닉").contains("/images/default-profile.png");
    }

    @Test
    void 닉네임을_바꾸면_다시_로그인하지_않아도_헤더에_바로_반영() throws Exception {
        signupAndLogin("nick@test.com", "옛닉네임", null);

        HttpResponse<String> res = updateProfile("새닉네임", false, null);
        assertThat(res.statusCode()).isEqualTo(302);
        assertThat(location(res)).endsWith("/mypage/profile");

        assertThat(get("/mypage/profile").body()).contains("프로필이 수정되었습니다.");
        assertThat(get("/").body()).contains("새닉네임").doesNotContain("옛닉네임");
        assertThat(userRepository.findByEmail("nick@test.com").orElseThrow().getNickname()).isEqualTo("새닉네임");
    }

    @Test
    void 다른_사람_닉네임은_못_쓰고_내_닉네임은_그대로_저장_가능() throws Exception {
        signup("other@test.com", "abcd1234", "남의닉", null);
        signupAndLogin("mine@test.com", "내닉", null);

        HttpResponse<String> dup = updateProfile("남의닉", false, null);
        assertThat(dup.statusCode()).isEqualTo(200);
        assertThat(dup.body()).contains("이미 사용 중인 닉네임입니다.");

        HttpResponse<String> same = updateProfile("내닉", false, null);
        assertThat(same.statusCode()).isEqualTo(302);

        // 중복확인 API: 로그인한 상태에서 내 닉네임은 '사용 가능'
        assertThat(get("/api/members/check-nickname?nickname=" + enc("내닉")).body())
                .contains("\"available\":true").contains("현재 사용 중인 닉네임");
        assertThat(get("/api/members/check-nickname?nickname=" + enc("남의닉")).body())
                .contains("\"available\":false");
    }

    @Test
    void 사진을_바꾸면_이전_파일은_지워지고_삭제하면_기본_이미지() throws Exception {
        signupAndLogin("photo@test.com", "사진닉", new Upload("a.png", "image/png", PNG_1PX));
        String oldUrl = userRepository.findByEmail("photo@test.com").orElseThrow().getProfileImage();
        assertThat(getBytes(oldUrl).statusCode()).isEqualTo(200);

        // 사진 변경
        updateProfile("사진닉", false, new Upload("b.gif", "image/gif", GIF_1PX));
        String newUrl = userRepository.findByEmail("photo@test.com").orElseThrow().getProfileImage();
        assertThat(newUrl).isNotEqualTo(oldUrl).endsWith(".gif");
        assertThat(getBytes(newUrl).statusCode()).isEqualTo(200);
        assertThat(getBytes(oldUrl).statusCode()).isEqualTo(404);
        assertThat(get("/").body()).contains(newUrl);

        // 사진 삭제 → 기본 이미지
        updateProfile("사진닉", true, null);
        User user = userRepository.findByEmail("photo@test.com").orElseThrow();
        assertThat(user.getProfileImage()).isNull();
        assertThat(getBytes(newUrl).statusCode()).isEqualTo(404);
        assertThat(get("/").body()).contains("/images/default-profile.png");
    }

    @Test
    void 비밀번호_변경() throws Exception {
        signupAndLogin("pw@test.com", "비번닉", null);

        HttpResponse<String> wrong = postForm("/mypage/password", Map.of(
                "currentPassword", "wrong1234", "newPassword", "newpass123", "newPasswordConfirm", "newpass123"),
                csrfFrom("/mypage/profile"));
        assertThat(wrong.body()).contains("현재 비밀번호가 올바르지 않습니다.");

        HttpResponse<String> mismatch = postForm("/mypage/password", Map.of(
                "currentPassword", "abcd1234", "newPassword", "newpass123", "newPasswordConfirm", "newpass999"),
                csrfFrom("/mypage/profile"));
        assertThat(mismatch.body()).contains("비밀번호 확인이 일치하지 않습니다.");

        HttpResponse<String> ok = postForm("/mypage/password", Map.of(
                "currentPassword", "abcd1234", "newPassword", "newpass123", "newPasswordConfirm", "newpass123"),
                csrfFrom("/mypage/profile"));
        assertThat(location(ok)).endsWith("/mypage/profile");

        // 새 비밀번호로만 로그인 가능
        newBrowser();
        assertThat(location(login("pw@test.com", "abcd1234"))).contains("error");
        assertThat(location(login("pw@test.com", "newpass123"))).doesNotContain("error");
    }

    @Test
    void 회원_탈퇴() throws Exception {
        signupAndLogin("bye@test.com", "탈퇴닉", new Upload("a.png", "image/png", PNG_1PX));
        String photoUrl = userRepository.findByEmail("bye@test.com").orElseThrow().getProfileImage();

        // 비밀번호 틀림 → 탈퇴 안 됨
        HttpResponse<String> wrong = postForm("/mypage/withdraw",
                Map.of("password", "wrong1234", "agree", "true"), csrfFrom("/mypage/profile"));
        assertThat(wrong.body()).contains("비밀번호가 올바르지 않습니다.");
        assertThat(userRepository.existsByEmail("bye@test.com")).isTrue();

        // 동의 체크 안 함 → 탈퇴 안 됨
        HttpResponse<String> noAgree = postForm("/mypage/withdraw",
                Map.of("password", "abcd1234"), csrfFrom("/mypage/profile"));
        assertThat(noAgree.body()).contains("탈퇴 안내를 확인하고 체크해 주세요.");
        assertThat(userRepository.existsByEmail("bye@test.com")).isTrue();

        // 정상 탈퇴
        HttpResponse<String> ok = postForm("/mypage/withdraw",
                Map.of("password", "abcd1234", "agree", "true"), csrfFrom("/mypage/profile"));
        assertThat(ok.statusCode()).isEqualTo(302);
        assertThat(userRepository.existsByEmail("bye@test.com")).isFalse();
        assertThat(getBytes(photoUrl).statusCode()).isEqualTo(404);

        // 로그아웃 상태가 되고, 다시 로그인도 안 됨
        assertThat(location(get("/mypage/profile"))).endsWith("/login");
        assertThat(location(login("bye@test.com", "abcd1234"))).contains("error");
    }

    @Test
    void 비로그인은_마이페이지_접근_불가() throws Exception {
        assertThat(location(get("/mypage/profile"))).endsWith("/login");
        assertThat(location(get("/mypage"))).endsWith("/login");
    }
}
