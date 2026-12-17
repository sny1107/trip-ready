package com.tripready.domain.notice.service;

import com.tripready.domain.notice.entity.Notice;
import com.tripready.domain.notice.entity.NoticeCategory;
import com.tripready.domain.notice.repository.NoticeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 공지사항이 하나도 없을 때만 기본 공지를 넣어 줍니다. (이미 있으면 아무것도 안 함)
 * 끄고 싶으면 application.properties 에 app.notice.sample-data=false
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.notice.sample-data", havingValue = "true", matchIfMissing = true)
public class NoticeSampleDataInitializer implements ApplicationRunner {

    private final NoticeRepository noticeRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (noticeRepository.count() > 0) {
            return;
        }
        // 오래된 글부터 저장 → 목록에서는 최신순으로 보임
        noticeRepository.saveAll(List.of(
                notice(NoticeCategory.NOTICE, "여행 정보 출처 및 업데이트 안내", false, """
                        안녕하세요, 트래블비서입니다.

                        트래블비서의 여행 정보는 아래 공공·외부 데이터를 바탕으로 제공됩니다.

                        - 비자 · 입국 정보, 여행경보 단계: 외교부 공공데이터
                        - 환율: 외부 환율 API (매일 갱신)
                        - 공항 · 항공편 정보: 인천국제공항공사, 한국공항공사 공공데이터

                        정보는 주기적으로 업데이트되지만 실제 상황과 차이가 있을 수 있습니다.
                        출국 전에는 항공사, 대사관 등 공식 기관을 통해 꼭 다시 확인해 주세요.

                        감사합니다."""),
                notice(NoticeCategory.UPDATE, "아이디 · 비밀번호 찾기 기능이 추가되었습니다", false, """
                        안녕하세요, 트래블비서입니다.

                        로그인 화면에서 아이디 찾기와 비밀번호 찾기를 이용하실 수 있습니다.

                        ■ 아이디 찾기
                        실명과 생년월일을 입력하면 가입한 이메일을 일부 가려서 안내해 드립니다.

                        ■ 비밀번호 찾기
                        이메일, 실명, 생년월일, 보안 질문 답변을 확인한 뒤 새 비밀번호를 설정할 수 있습니다.

                        ※ 기존 회원님은 [마이페이지 > 아이디·비밀번호 찾기 정보]에서 정보를 먼저 등록해 주세요.
                        ※ 카카오 · 네이버 · 구글로 가입한 회원은 해당 서비스에서 계정을 관리해 주세요.

                        감사합니다."""),
                notice(NoticeCategory.UPDATE, "AI 여행 브리핑 이용 시 참고해 주세요", false, """
                        안녕하세요, 트래블비서입니다.

                        여행 정보 조회 시 제공되는 '여행 유의사항'과 '유사 조건 대체 여행지 추천'은
                        외교부 안전 정보를 바탕으로 AI(Google Gemini)가 생성한 내용입니다.

                        - AI가 만든 정보는 실제와 다를 수 있습니다.
                        - 출국 전에는 외교부 해외안전여행 사이트에서 최신 정보를 꼭 확인해 주세요.
                        - AI 브리핑을 불러오지 못하면 기본 안내가 대신 표시됩니다.

                        감사합니다."""),
                notice(NoticeCategory.NOTICE, "여행 정보 조회는 로그인 후 이용 가능합니다", true, """
                        안녕하세요, 트래블비서입니다.

                        보다 안정적인 서비스 제공을 위해 [여행 정보 조회] 기능은 로그인한 회원만 이용하실 수 있습니다.

                        - 메인 화면 보기, 방문 국가 · 도시 선택은 로그인 없이 가능합니다.
                        - [여행 정보 조회]를 누르면 로그인 화면으로 이동하며, 로그인 후 메인 화면으로 돌아옵니다.
                        - 회원가입은 이메일 또는 카카오 · 네이버 · 구글 계정으로 간편하게 하실 수 있습니다.

                        감사합니다."""),
                notice(NoticeCategory.NOTICE, "트래블비서 서비스를 오픈했습니다", true, """
                        안녕하세요, 트래블비서입니다.

                        해외여행 준비, 이제 한 곳에서 확인하세요!
                        방문 국가와 도시, 체류 기간만 선택하면 여행에 필요한 정보를 한눈에 정리해 드립니다.

                        ■ 주요 기능
                        - 비자 여부 및 종류, 필수 입국 서류
                        - 환율 및 통화 정보
                        - 이용 가능한 국제공항 및 비행시간
                        - 외교부 여행경보 단계
                        - 현지 통신 안내 (로밍 · eSIM · 유심 · 포켓 와이파이)
                        - AI 여행 유의사항 브리핑 및 대체 여행지 추천

                        설레는 여행 준비, 트래블비서가 함께하겠습니다.
                        감사합니다.""")
        ));
        log.info("기본 공지사항 5건을 등록했습니다.");
    }

    private Notice notice(NoticeCategory category, String title, boolean pinned, String content) {
        return Notice.builder().category(category).title(title).content(content).pinned(pinned).build();
    }
}
