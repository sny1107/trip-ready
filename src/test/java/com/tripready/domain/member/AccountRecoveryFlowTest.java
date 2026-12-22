package com.tripready.domain.member;

import com.tripready.domain.member.entity.AuthProvider;
import com.tripready.domain.member.entity.Gender;
import com.tripready.domain.member.entity.Role;
import com.tripready.domain.member.entity.SecurityQuestion;
import com.tripready.domain.member.entity.User;
import com.tripready.domain.member.repository.UserRepository;
import com.tripready.domain.member.service.OAuthAttributes;
import com.tripready.domain.member.service.RecoveryAttemptLimiter;
import com.tripready.domain.member.service.SocialMemberService;
import com.tripready.support.WebFlowTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** 회원가입 본인 확인 정보, 아이디 찾기, 비밀번호 찾기, 마이페이지 찾기 정보 등록 */
class AccountRecoveryFlowTest extends WebFlowTestSupport {

    @Autowired UserRepository userRepository;
    @Autowired RecoveryAttemptLimiter limiter;
    @Autowired SocialMemberService socialMemberService;
    @Autowired PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        limiter.clear();
        newBrowser();
    }

    private HttpResponse<String> findId(String name, String birthDate) throws Exception {
        return postForm("/find-id", Map.of("name", name, "birthDate", birthDate), csrfFrom("/find-id"));
    }

    private HttpResponse<String> findPassword(String email, String name, String birthDate,
                                              String question, String answer, String newPw) throws Exception {
        Map<String, String> form = new LinkedHashMap<>();
        form.put("email", email);
        form.put("name", name);
        form.put("birthDate", birthDate);
        form.put("securityQuestion", question);
        form.put("securityAnswer", answer);
        form.put("newPassword", newPw);
        form.put("newPasswordConfirm", newPw);
        return postForm("/find-password", form, csrfFrom("/find-password"));
    }

    // ---------- 회원가입 ----------

    @Test
    void 회원가입하면_본인_확인_정보가_저장되고_답은_암호화된다() throws Exception {
        signupWith("hong@test.com", "abcd1234", "길동이", "홍길동", "1999-05-05", "MALE", "FAVORITE_IDOL", "BTS");

        User user = userRepository.findByEmail("hong@test.com").orElseThrow();
        assertThat(user.getName()).isEqualTo("홍길동");
        assertThat(user.getBirthDate()).isEqualTo(LocalDate.of(1999, 5, 5));
        assertThat(user.getGender()).isEqualTo(Gender.MALE);
        assertThat(user.getSecurityQuestion()).isEqualTo(SecurityQuestion.FAVORITE_IDOL);
        assertThat(user.getSecurityAnswer()).isNotEqualTo("bts").startsWith("$2a$");
    }

    @Test
    void 본인_확인_정보가_없으면_가입_불가() throws Exception {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("email", "missing@test.com");
        fields.put("password", "abcd1234");
        fields.put("passwordConfirm", "abcd1234");
        fields.put("nickname", "빠진정보");
        fields.put("agreeTerms", "true");
        fields.put("agreePrivacy", "true");

        HttpResponse<String> res = multipart("/signup", "/signup", fields, "profileImage", null);
        assertThat(res.body()).contains("이름을 입력해 주세요.")
                .contains("생년월일을 입력해 주세요.")
                .contains("성별을 선택해 주세요.")
                .contains("보안 질문을 선택해 주세요.")
                .contains("보안 질문의 답을 입력해 주세요.");
        assertThat(userRepository.existsByEmail("missing@test.com")).isFalse();
    }

    @Test
    void 회원가입_화면에_보안_질문_13개와_성별이_있다() throws Exception {
        String page = get("/signup").body();
        for (SecurityQuestion q : SecurityQuestion.values()) {
            assertThat(page).contains(q.getLabel());
        }
        assertThat(page).contains("내가 제일 좋아하는 아이돌은?").contains("value=\"MALE\"").contains("value=\"FEMALE\"");
        assertThat(get("/login").body()).contains("/find-id").contains("/find-password");
    }

    // ---------- 아이디 찾기 ----------

    @Test
    void 아이디_찾기는_가린_이메일을_보여준다() throws Exception {
        signupWith("findme@test.com", "abcd1234", "찾는사람", "김여행", "2001-03-04", "FEMALE", "TREASURE", "곰인형");

        HttpResponse<String> res = findId("  김여행 ", "2001-03-04");
        assertThat(res.statusCode()).isEqualTo(200);
        assertThat(res.body()).contains("fi****@test.com").doesNotContain("findme@test.com");
    }

    @Test
    void 이름과_생일이_같은_회원이_여럿이면_모두_보여준다() throws Exception {
        signupWith("aa1@test.com", "abcd1234", "동명1", "이수진", "1998-08-08", "FEMALE", "TREASURE", "a");
        signupWith("bb2@test.com", "abcd1234", "동명2", "이수진", "1998-08-08", "FEMALE", "TREASURE", "b");

        assertThat(findId("이수진", "1998-08-08").body()).contains("aa***@test.com").contains("bb***@test.com");
    }

    @Test
    void 아이디_찾기_정보가_안_맞으면_안내() throws Exception {
        signupWith("x@test.com", "abcd1234", "엑스", "박정보", "1990-01-01", "MALE", "TREASURE", "a");
        assertThat(findId("박정보", "1990-01-02").body()).contains("일치하는 회원 정보가 없습니다.");
    }

    // ---------- 비밀번호 찾기 ----------

    @Test
    void 비밀번호_찾기_성공하면_새_비밀번호로만_로그인된다() throws Exception {
        signupWith("pw@test.com", "abcd1234", "비번찾기", "최비번", "1995-12-25", "MALE", "FAVORITE_IDOL", "New Jeans");

        // 답은 띄어쓰기·대소문자 무시, 이메일도 대소문자 무시
        HttpResponse<String> res = findPassword("PW@test.com", "최비번", "1995-12-25", "FAVORITE_IDOL", "newjeans", "newpass123");
        assertThat(location(res)).endsWith("/login");
        assertThat(get("/login").body()).contains("비밀번호가 변경되었습니다.");

        assertThat(location(login("pw@test.com", "abcd1234"))).contains("error");
        newBrowser();
        assertThat(location(login("pw@test.com", "newpass123"))).doesNotContain("error");
    }

    @Test
    void 정보가_하나라도_틀리면_비밀번호가_바뀌지_않는다() throws Exception {
        signupWith("wrong@test.com", "abcd1234", "틀림", "정틀림", "1993-03-03", "FEMALE", "FIRST_PET", "초코");

        assertThat(findPassword("wrong@test.com", "정틀림", "1993-03-03", "FIRST_PET", "바닐라", "newpass123").body())
                .contains("입력한 정보가 회원 정보와 일치하지 않습니다.");
        assertThat(findPassword("wrong@test.com", "정틀림", "1993-03-03", "TREASURE", "초코", "newpass123").body())
                .contains("입력한 정보가 회원 정보와 일치하지 않습니다.");
        assertThat(findPassword("wrong@test.com", "다른이름", "1993-03-03", "FIRST_PET", "초코", "newpass123").body())
                .contains("입력한 정보가 회원 정보와 일치하지 않습니다.");

        assertThat(location(login("wrong@test.com", "abcd1234"))).doesNotContain("error");
    }

    @Test
    void 다섯_번_틀리면_맞아도_잠시_막힌다() throws Exception {
        signupWith("lock@test.com", "abcd1234", "잠금", "한잠금", "1992-02-02", "MALE", "TREASURE", "열쇠");

        for (int i = 0; i < 5; i++) {
            findPassword("lock@test.com", "한잠금", "1992-02-02", "TREASURE", "틀린답" + i, "newpass123");
        }
        HttpResponse<String> res = findPassword("lock@test.com", "한잠금", "1992-02-02", "TREASURE", "열쇠", "newpass123");
        assertThat(res.body()).contains("여러 번 틀려서 잠시 막혔습니다.");
        assertThat(location(login("lock@test.com", "abcd1234"))).doesNotContain("error");
    }

    @Test
    void 소셜_회원은_비밀번호_찾기_대상이_아니다() throws Exception {
        User social = socialMemberService.loginOrJoin(
                new OAuthAttributes(AuthProvider.GOOGLE, "g-1", "social@gmail.com", "구글회원", null));

        assertThat(findPassword(social.getEmail(), "구글회원", "2000-01-01", "TREASURE", "a", "newpass123").body())
                .contains("소셜 로그인으로 가입한 계정입니다.");
    }

    // ---------- 예전 회원: 마이페이지에서 등록 ----------

    @Test
    void 예전_회원은_마이페이지에서_찾기_정보를_등록하면_비밀번호를_찾을_수_있다() throws Exception {
        userRepository.save(User.builder()
                .email("old@test.com")
                .password(passwordEncoder.encode("abcd1234"))
                .nickname("옛날회원")
                .role(Role.USER)
                .build());
        login("old@test.com", "abcd1234");
        assertThat(get("/mypage/profile").body()).contains("아이디·비밀번호 찾기 정보가 아직 없어요");

        // 현재 비밀번호가 틀리면 저장 안 됨
        Map<String, String> form = new LinkedHashMap<>();
        form.put("name", "오래된");
        form.put("birthDate", "1985-07-07");
        form.put("gender", "FEMALE");
        form.put("securityQuestion", "MEMORABLE_TRIP");
        form.put("securityAnswer", "제주도");
        form.put("currentPassword", "wrong1234");
        assertThat(postForm("/mypage/recovery-info", form, csrfFrom("/mypage/profile")).body())
                .contains("현재 비밀번호가 올바르지 않습니다.");

        form.put("currentPassword", "abcd1234");
        HttpResponse<String> ok = postForm("/mypage/recovery-info", form, csrfFrom("/mypage/profile"));
        assertThat(location(ok)).endsWith("/mypage/profile");
        assertThat(get("/mypage/profile").body()).contains("찾기 정보가 저장되었습니다").contains("가장 기억에 남는 여행지는?");

        newBrowser();
        HttpResponse<String> reset = findPassword("old@test.com", "오래된", "1985-07-07", "MEMORABLE_TRIP", "제주 도", "newpass123");
        assertThat(location(reset)).endsWith("/login");
    }
}
