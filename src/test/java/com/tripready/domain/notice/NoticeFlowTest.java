package com.tripready.domain.notice;

import com.tripready.domain.member.entity.Role;
import com.tripready.domain.member.entity.User;
import com.tripready.domain.member.repository.UserRepository;
import com.tripready.domain.notice.entity.Notice;
import com.tripready.domain.notice.repository.NoticeRepository;
import com.tripready.support.WebFlowTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.net.http.HttpResponse;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** 공지사항: 로그인한 회원만 열람, 관리자만 작성·수정·삭제 */
class NoticeFlowTest extends WebFlowTestSupport {

    private static final String ADMIN_EMAIL = "notice-admin@test.com";
    private static final String ADMIN_PW = "admin1234";

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private NoticeRepository noticeRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private static final String USER_EMAIL = "notice-reader@test.com";
    private static final String USER_PW = "abcd1234";

    @BeforeEach
    void setUp() throws Exception {
        newBrowser();
        if (!userRepository.existsByEmail(ADMIN_EMAIL)) {
            userRepository.save(User.builder()
                    .email(ADMIN_EMAIL)
                    .password(passwordEncoder.encode(ADMIN_PW))
                    .nickname("공지관리자")
                    .role(Role.ADMIN)
                    .build());
        }
        if (!userRepository.existsByEmail(USER_EMAIL)) {
            userRepository.save(User.builder()
                    .email(USER_EMAIL)
                    .password(passwordEncoder.encode(USER_PW))
                    .nickname("공지독자")
                    .role(Role.USER)
                    .build());
        }
    }

    private void loginAsUser() throws Exception {
        login(USER_EMAIL, USER_PW);
    }

    @Test
    void anonymousIsRedirectedToLogin() throws Exception {
        HttpResponse<String> list = get("/notice");
        assertThat(list.statusCode()).isEqualTo(302);
        assertThat(location(list)).endsWith("/login");

        HttpResponse<String> detail = get("/notice/1");
        assertThat(detail.statusCode()).isEqualTo(302);
        assertThat(location(detail)).endsWith("/login");
    }

    @Test
    void loggedInUserCanReadNoticeListAndDetail() throws Exception {
        loginAsUser();
        Notice saved = noticeRepository.save(Notice.builder()
                .category(com.tripready.domain.notice.entity.NoticeCategory.NOTICE)
                .title("열람 테스트 공지").content("첫 줄\n둘째 줄").pinned(false).build());

        HttpResponse<String> list = get("/notice");
        assertThat(list.statusCode()).isEqualTo(200);
        assertThat(list.body()).contains("공지사항").contains("열람 테스트 공지");

        HttpResponse<String> detail = get("/notice/" + saved.getId());
        assertThat(detail.statusCode()).isEqualTo(200);
        assertThat(detail.body()).contains("열람 테스트 공지").contains("둘째 줄");

        // 조회수 증가
        assertThat(noticeRepository.findById(saved.getId()).orElseThrow().getViewCount()).isEqualTo(1);
    }

    @Test
    void missingNoticeRedirectsToList() throws Exception {
        loginAsUser();
        HttpResponse<String> res = get("/notice/999999");
        assertThat(res.statusCode()).isEqualTo(302);
        assertThat(location(res)).endsWith("/notice");
    }

    @Test
    void searchByTitle() throws Exception {
        loginAsUser();
        noticeRepository.save(Notice.builder()
                .category(com.tripready.domain.notice.entity.NoticeCategory.MAINTENANCE)
                .title("검색용 점검 안내").content("내용").pinned(false).build());

        String body = get("/notice?keyword=" + enc("검색용")).body();
        assertThat(body).contains("검색용 점검 안내");
        assertThat(get("/notice?keyword=" + enc("없는키워드xyz")).body()).contains("검색 결과가 없습니다");
    }

    @Test
    void sampleNoticesAreCreatedOnStartup() throws Exception {
        loginAsUser();
        assertThat(get("/notice").body()).contains("트래블비서 서비스를 오픈했습니다");
    }

    @Test
    void anonymousAndNormalUserCannotManageNotices() throws Exception {
        HttpResponse<String> anon = get("/admin/notices");
        assertThat(anon.statusCode()).isEqualTo(302);
        assertThat(location(anon)).endsWith("/login");

        loginAsUser();
        assertThat(get("/admin/notices").statusCode()).isEqualTo(403);
    }

    @Test
    void adminCanCreateEditAndDeleteNotice() throws Exception {
        login(ADMIN_EMAIL, ADMIN_PW);
        assertThat(get("/admin/notices").statusCode()).isEqualTo(200);

        // 등록
        HttpResponse<String> created = postForm("/admin/notices", Map.of(
                "category", "UPDATE", "title", "관리자 작성 공지", "content", "새 기능 안내", "pinned", "true"),
                csrfFrom("/admin/notices/new"));
        assertThat(created.statusCode()).isEqualTo(302);
        assertThat(location(created)).endsWith("/admin/notices");

        Notice notice = noticeRepository.findAll().stream()
                .filter(n -> n.getTitle().equals("관리자 작성 공지")).findFirst().orElseThrow();
        assertThat(notice.isPinned()).isTrue();

        // 수정
        HttpResponse<String> updated = postForm("/admin/notices/" + notice.getId(), Map.of(
                "category", "NOTICE", "title", "관리자 수정 공지", "content", "수정된 내용"),
                csrfFrom("/admin/notices/" + notice.getId() + "/edit"));
        assertThat(updated.statusCode()).isEqualTo(302);
        Notice after = noticeRepository.findById(notice.getId()).orElseThrow();
        assertThat(after.getTitle()).isEqualTo("관리자 수정 공지");
        assertThat(after.isPinned()).isFalse();

        // 삭제
        HttpResponse<String> deleted = postForm("/admin/notices/" + notice.getId() + "/delete", Map.of(),
                csrfFrom("/admin/notices"));
        assertThat(deleted.statusCode()).isEqualTo(302);
        assertThat(noticeRepository.findById(notice.getId())).isEmpty();
    }

    @Test
    void emptyTitleShowsValidationError() throws Exception {
        login(ADMIN_EMAIL, ADMIN_PW);
        HttpResponse<String> res = postForm("/admin/notices", Map.of(
                "category", "NOTICE", "title", "", "content", "내용"),
                csrfFrom("/admin/notices/new"));
        assertThat(res.statusCode()).isEqualTo(200);
        assertThat(res.body()).contains("제목을 입력해 주세요.");
    }

    @Test
    void htmlInNoticeIsEscaped() throws Exception {
        loginAsUser();
        Notice saved = noticeRepository.save(Notice.builder()
                .category(com.tripready.domain.notice.entity.NoticeCategory.NOTICE)
                .title("<script>alert(1)</script>").content("<b>굵게</b>").pinned(false).build());

        String body = get("/notice/" + saved.getId()).body();
        assertThat(body).doesNotContain("<script>alert(1)</script>");
        assertThat(body).contains("&lt;script&gt;");
    }
}
