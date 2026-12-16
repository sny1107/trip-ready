package com.tripready.domain.member;

import com.tripready.domain.member.entity.User;
import com.tripready.domain.member.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import java.io.ByteArrayOutputStream;
import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 실제 서버(Tomcat)를 띄워 브라우저처럼 회원가입 → 로그인 → 로그아웃 흐름을 확인합니다.
 * DB는 테스트용 메모리 DB(H2)를 씁니다.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class SignupLoginFlowTest {

    // 가장 작은 정상 PNG (1x1)
    private static final byte[] PNG_1PX = java.util.Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNkYPhfDwAChwGA60e6kgAAAABJRU5ErkJggg==");

    @LocalServerPort
    int port;

    @Autowired
    UserRepository userRepository;

    HttpClient browser;

    @BeforeEach
    void newBrowser() {
        userRepository.deleteAll();
        browser = HttpClient.newBuilder()
                .cookieHandler(new CookieManager())
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    @Test
    void 회원가입_후_로그인하면_헤더에_닉네임이_보인다() throws Exception {
        HttpResponse<String> res = signup("trip@test.com", "abcd1234", "abcd1234", "여행자", null);
        assertThat(res.statusCode()).isEqualTo(302);
        assertThat(res.headers().firstValue("Location").orElse("")).endsWith("/login");

        User saved = userRepository.findByEmail("trip@test.com").orElseThrow();
        assertThat(saved.getPassword()).isNotEqualTo("abcd1234").startsWith("$2a$");   // 암호화 확인
        assertThat(saved.getProfileImageOrDefault()).isEqualTo("/images/default-profile.png");

        // 가입 완료 안내 문구
        assertThat(get("/login").body()).contains("회원가입이 완료되었습니다");

        // 로그인
        HttpResponse<String> login = postForm("/login", Map.of("email", "TRIP@test.com ", "password", "abcd1234"), csrfFrom("/login"));
        assertThat(login.statusCode()).isEqualTo(302);
        assertThat(login.headers().firstValue("Location").orElse("")).doesNotContain("error");

        String main = get("/").body();
        assertThat(main).contains("여행자").contains("마이페이지").doesNotContain(">관리자<");
        // 로그아웃 버튼은 헤더가 아니라 마이페이지에 있음
        assertThat(main).doesNotContain("로그아웃");
        assertThat(get("/mypage/profile").body()).contains("로그아웃");

        // 로그인 상태에서는 /login, /signup 접근 시 메인으로
        assertThat(get("/login").statusCode()).isEqualTo(302);

        // 로그아웃
        HttpResponse<String> logout = postForm("/logout", Map.of(), csrfFrom("/mypage/profile"));
        assertThat(logout.statusCode()).isEqualTo(302);
        assertThat(get("/").body()).contains("회원가입").doesNotContain("여행자");
    }

    @Test
    void 비밀번호가_틀리면_로그인_실패() throws Exception {
        signup("a@test.com", "abcd1234", "abcd1234", "에이", null);
        HttpResponse<String> login = postForm("/login", Map.of("email", "a@test.com", "password", "wrong1234"), csrfFrom("/login"));
        assertThat(login.headers().firstValue("Location").orElse("")).contains("/login?error");
        assertThat(get("/login?error").body()).contains("이메일 또는 비밀번호가 올바르지 않습니다");
    }

    @Test
    void 닉네임_이메일_중복이면_가입이_막힌다() throws Exception {
        signup("first@test.com", "abcd1234", "abcd1234", "중복닉", null);

        HttpResponse<String> dupNick = signup("second@test.com", "abcd1234", "abcd1234", "중복닉", null);
        assertThat(dupNick.statusCode()).isEqualTo(200);
        assertThat(dupNick.body()).contains("이미 사용 중인 닉네임입니다.");

        HttpResponse<String> dupEmail = signup("FIRST@test.com", "abcd1234", "abcd1234", "다른닉", null);
        assertThat(dupEmail.body()).contains("이미 가입된 이메일입니다.");

        assertThat(userRepository.count()).isEqualTo(1);
    }

    @Test
    void 중복확인_API() throws Exception {
        signup("api@test.com", "abcd1234", "abcd1234", "사용중", null);

        assertThat(get("/api/members/check-nickname?nickname=" + enc("사용중")).body())
                .contains("\"success\":true").contains("\"available\":false");
        assertThat(get("/api/members/check-nickname?nickname=" + enc("새닉네임")).body())
                .contains("\"available\":true");
        assertThat(get("/api/members/check-nickname?nickname=" + enc("a")).body())
                .contains("\"available\":false").contains("2~12자");
        assertThat(get("/api/members/check-email?email=" + enc("API@test.com")).body())
                .contains("\"available\":false");
    }

    @Test
    void 입력값_검증() throws Exception {
        HttpResponse<String> weak = signup("v@test.com", "short", "short", "검증", null);
        assertThat(weak.body()).contains("영문과 숫자를 포함해 8~20자");

        HttpResponse<String> mismatch = signup("v@test.com", "abcd1234", "abcd9999", "검증", null);
        assertThat(mismatch.body()).contains("비밀번호 확인이 일치하지 않습니다.");

        assertThat(userRepository.count()).isZero();
    }

    @Test
    void 프로필_사진_업로드와_가짜_이미지_차단() throws Exception {
        HttpResponse<String> ok = signup("p@test.com", "abcd1234", "abcd1234", "사진있음",
                new Upload("me.PNG", "image/png", PNG_1PX));
        assertThat(ok.statusCode()).isEqualTo(302);
        String url = userRepository.findByEmail("p@test.com").orElseThrow().getProfileImage();
        assertThat(url).startsWith("/uploads/profile/").endsWith(".png");

        // 저장된 사진을 주소로 볼 수 있어야 함
        HttpResponse<byte[]> img = browser.send(HttpRequest.newBuilder(uri(url)).build(), HttpResponse.BodyHandlers.ofByteArray());
        assertThat(img.statusCode()).isEqualTo(200);
        assertThat(img.body()).isEqualTo(PNG_1PX);

        // 확장자만 png 인 텍스트 파일은 거부
        HttpResponse<String> fake = signup("f@test.com", "abcd1234", "abcd1234", "가짜사진",
                new Upload("hack.png", "image/png", "<script>".getBytes()));
        assertThat(fake.body()).contains("이미지만 올릴 수 있습니다");
        assertThat(userRepository.existsByEmail("f@test.com")).isFalse();
    }

    @Test
    void 비로그인이면_마이페이지_관리자_접근_차단() throws Exception {
        assertThat(get("/mypage").headers().firstValue("Location").orElse("")).endsWith("/login");
        assertThat(get("/admin").headers().firstValue("Location").orElse("")).endsWith("/login");
    }

    // ---------- 도우미 ----------

    record Upload(String filename, String contentType, byte[] bytes) {}

    private HttpResponse<String> signup(String email, String pw, String pw2, String nickname, Upload file) throws Exception {
        String csrf = csrfFrom("/signup");
        String boundary = "----trip" + UUID.randomUUID();
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        Map<String, String> fields = new java.util.LinkedHashMap<>();
        fields.put("_csrf", csrf);
        fields.put("email", email);
        fields.put("password", pw);
        fields.put("passwordConfirm", pw2);
        fields.put("nickname", nickname);
        fields.put("name", "테스트");
        fields.put("birthDate", "2000-01-01");
        fields.put("gender", "MALE");
        fields.put("securityQuestion", "TREASURE");
        fields.put("securityAnswer", "황금열쇠");
        fields.put("agreeTerms", "true");
        fields.put("agreePrivacy", "true");
        for (var f : fields.entrySet()) {
            body.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + f.getKey()
                    + "\"\r\n\r\n" + f.getValue() + "\r\n").getBytes(StandardCharsets.UTF_8));
        }
        if (file != null) {
            body.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"profileImage\"; filename=\""
                    + file.filename() + "\"\r\nContent-Type: " + file.contentType() + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
            body.write(file.bytes());
            body.write("\r\n".getBytes(StandardCharsets.UTF_8));
        }
        body.write(("--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        return browser.send(HttpRequest.newBuilder(uri("/signup"))
                        .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                        .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray())).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> postForm(String path, Map<String, String> form, String csrf) throws Exception {
        StringBuilder sb = new StringBuilder("_csrf=").append(enc(csrf));
        form.forEach((k, v) -> sb.append('&').append(k).append('=').append(enc(v)));
        return browser.send(HttpRequest.newBuilder(uri(path))
                        .header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString(sb.toString())).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> get(String path) throws Exception {
        return browser.send(HttpRequest.newBuilder(uri(path)).build(), HttpResponse.BodyHandlers.ofString());
    }

    private String csrfFrom(String page) throws Exception {
        String html = get(page).body();
        Matcher m = Pattern.compile("name=\"_csrf\" value=\"([^\"]+)\"").matcher(html);
        if (m.find()) return m.group(1);
        m = Pattern.compile("<meta name=\"_csrf\" content=\"([^\"]+)\"").matcher(html);
        if (m.find()) return m.group(1);
        throw new IllegalStateException("CSRF 토큰 없음: " + page);
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }
}
