package com.tripready.support;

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
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 실제 서버(Tomcat)를 띄우고, 쿠키를 기억하는 "가짜 브라우저"로 화면 흐름을 테스트하는 공통 도우미.
 * DB는 테스트용 메모리 DB(H2)라서 팀 공용 DB를 건드리지 않습니다.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public abstract class WebFlowTestSupport {

    /** 가장 작은 정상 PNG (1x1) */
    protected static final byte[] PNG_1PX = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNkYPhfDwAChwGA60e6kgAAAABJRU5ErkJggg==");

    /** 가장 작은 정상 GIF (1x1) */
    protected static final byte[] GIF_1PX = Base64.getDecoder().decode(
            "R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7");

    @LocalServerPort
    protected int port;

    protected HttpClient browser;

    /** 가짜 브라우저의 쿠키 보관함 (세션·자동 로그인 쿠키 확인용) */
    protected CookieManager cookies;

    public record Upload(String filename, String contentType, byte[] bytes) {}

    protected void newBrowser() {
        cookies = new CookieManager();
        browser = HttpClient.newBuilder()
                .cookieHandler(cookies)
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    protected HttpResponse<String> signup(String email, String pw, String nickname, Upload file) throws Exception {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("email", email);
        fields.put("password", pw);
        fields.put("passwordConfirm", pw);
        fields.put("nickname", nickname);
        fields.put("name", "테스트");
        fields.put("birthDate", "2000-01-01");
        fields.put("gender", "MALE");
        fields.put("securityQuestion", "TREASURE");
        fields.put("securityAnswer", "황금열쇠");
        fields.put("agreeTerms", "true");
        fields.put("agreePrivacy", "true");
        return multipart("/signup", "/signup", fields, "profileImage", file);
    }

    /** 본인 확인 정보까지 직접 정해서 가입 (아이디·비밀번호 찾기 테스트용) */
    protected HttpResponse<String> signupWith(String email, String pw, String nickname, String name,
                                              String birthDate, String gender,
                                              String question, String answer) throws Exception {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("email", email);
        fields.put("password", pw);
        fields.put("passwordConfirm", pw);
        fields.put("nickname", nickname);
        fields.put("name", name);
        fields.put("birthDate", birthDate);
        fields.put("gender", gender);
        fields.put("securityQuestion", question);
        fields.put("securityAnswer", answer);
        fields.put("agreeTerms", "true");
        fields.put("agreePrivacy", "true");
        HttpResponse<String> res = multipart("/signup", "/signup", fields, "profileImage", null);
        // 실제 브라우저처럼 가입 후 로그인 화면까지 이동 (가입 완료 안내를 여기서 소비)
        if (res.statusCode() == 302) {
            get(location(res).replaceFirst("^https?://[^/]+", ""));
        }
        return res;
    }

    protected HttpResponse<String> login(String email, String password) throws Exception {
        return postForm("/login", Map.of("email", email, "password", password), csrfFrom("/login"));
    }

    /** csrfPage 에서 CSRF 토큰을 꺼낸 뒤 multipart 로 POST */
    protected HttpResponse<String> multipart(String path, String csrfPage, Map<String, String> fields,
                                             String fileField, Upload file) throws Exception {
        String csrf = csrfFrom(csrfPage);
        String boundary = "----trip" + UUID.randomUUID();
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        Map<String, String> all = new LinkedHashMap<>();
        all.put("_csrf", csrf);
        all.putAll(fields);
        for (var f : all.entrySet()) {
            body.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + f.getKey()
                    + "\"\r\n\r\n" + f.getValue() + "\r\n").getBytes(StandardCharsets.UTF_8));
        }
        if (file != null) {
            body.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + fileField + "\"; filename=\""
                    + file.filename() + "\"\r\nContent-Type: " + file.contentType() + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
            body.write(file.bytes());
            body.write("\r\n".getBytes(StandardCharsets.UTF_8));
        }
        body.write(("--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        return browser.send(HttpRequest.newBuilder(uri(path))
                        .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                        .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray())).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    protected HttpResponse<String> postForm(String path, Map<String, String> form, String csrf) throws Exception {
        StringBuilder sb = new StringBuilder("_csrf=").append(enc(csrf));
        form.forEach((k, v) -> sb.append('&').append(k).append('=').append(enc(v)));
        return browser.send(HttpRequest.newBuilder(uri(path))
                        .header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString(sb.toString())).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    protected HttpResponse<String> get(String path) throws Exception {
        return browser.send(HttpRequest.newBuilder(uri(path)).build(), HttpResponse.BodyHandlers.ofString());
    }

    protected HttpResponse<byte[]> getBytes(String path) throws Exception {
        return browser.send(HttpRequest.newBuilder(uri(path)).build(), HttpResponse.BodyHandlers.ofByteArray());
    }

    /** 이름이 name 인 쿠키가 있는지 */
    protected boolean hasCookie(String name) {
        return cookies.getCookieStore().getCookies().stream().anyMatch(c -> c.getName().equals(name));
    }

    /** 이름이 name 인 쿠키 지우기 (예: JSESSIONID 를 지워 "브라우저를 껐다 켠" 상황 만들기) */
    protected void removeCookie(String name) {
        cookies.getCookieStore().getCookies().stream()
                .filter(c -> c.getName().equals(name))
                .toList()
                .forEach(c -> cookies.getCookieStore().remove(null, c));
    }

    protected String location(HttpResponse<?> res) {
        return res.headers().firstValue("Location").orElse("");
    }

    protected String csrfFrom(String page) throws Exception {
        String html = get(page).body();
        Matcher m = Pattern.compile("name=\"_csrf\" value=\"([^\"]+)\"").matcher(html);
        if (m.find()) return m.group(1);
        m = Pattern.compile("<meta name=\"_csrf\" content=\"([^\"]+)\"").matcher(html);
        if (m.find()) return m.group(1);
        throw new IllegalStateException("CSRF 토큰 없음: " + page);
    }

    protected URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    protected static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }
}
