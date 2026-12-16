# 트립래디(TripReady) 웹 애플리케이션 작업 계획서 (C안: 유저 스키마 반영 · 표준 난이도)

> **C안 핵심 변경 포인트**
> 1. **`users` 테이블 개편:** `preferred_airport`(선호 공항) 컬럼을 제거하고, **`profile_image`**(프로필 사진 경로/URL) 컬럼을 추가하며 **`nickname(UK)`**(닉네임 중복 방지) 제약을 적용합니다.
> 2. **기존 A·B안과 동일한 기능·기술 난이도 유지:** 확보한 공공데이터 API 5종(공항 2종, 외교부 3종), 환율 API(한국수출입은행 / `open.er-api.com` 양안), Google Gemini API를 모두 포괄하는 풀스택 아키텍처로 구성합니다.
> 3. **외부 API 전담제 & AI 최종 단계 배치:** 외부 데이터 API 연동(BE 3)과 메인 대시보드·AI 브리핑(BE 2)을 분리해 개발 효율을 높이고, 현지 통신 안내는 불필요한 인원 필터 버튼을 제거해 깔끔한 정보 카드로 정리합니다.
> 4. **설정 파일 `.properties` 통일:** 팀원 편의를 위해 `application.properties` 및 `application-secret.properties` 방식을 사용합니다.

---

## 1. 프로젝트 개요 및 API 취사선택 가이드

본 프로젝트는 **대한민국 출발(일반여권 기준) 여행자**가 국가·도시·체류 기간만 입력하면 비자, 입국 서류, 환율, 취항 공항, 여행경보, 통신 안내, AI 유의사항 브리핑 및 대체 여행지 추천을 한눈에 확인할 수 있는 원스톱 웹 서비스 구축을 목표로 합니다.

**DB-First(화면은 항상 우리 DB에서 빠르게 조회하고, 외부 API는 DB를 채우거나 캐싱하는 용도로만 사용)** 전략을 핵심 원칙으로 삼습니다.

| 구분 | 대상 API | 적용 순서 | 담당 및 활용 전략 |
|---|---|---|---|
| **환율** | **한국수출입은행 API** 또는 **`open.er-api.com`** | **1순위 (초반)** | **[BE 3]** 주기적 배치(예: 3시간 간격)로 환율 DB 캐싱 (공식 고시 환율 중시 시 수출입은행, 초기 안정성·간편함 중시 시 `open.er-api.com`) |
| **취항 공항** | **인천국제공항공사_항공기 운항 현황 상세 조회**<br>**한국공항공사_실시간 항공기 운항정보 조회_GW** | **2순위 (중반)** | **[BE 3]** 인천 및 지방 국제공항의 실제 취항 노선 여부를 누적 확인해 DB 갱신 (평균 비행시간은 DB 마스터 데이터와 결합) |
| **외교부 정보** | **외교부_국가·지역별 입국허가요건**<br>**외교부_국가별 기본정보**<br>**외교부_국가·지역별 여행경보** | **3순위 (선택)** | **[BE 3]** 초기엔 15~20개국 마스터 데이터를 DB에 직접 입력하고, 여유 시 자동 갱신 배치로 연결 |
| **AI 브리핑** | **Google Gemini API** | **최종 단계 (마무리)** | **[BE 2]** 모든 DB 데이터가 안정화된 뒤 하단 유의사항 브리핑 & 대체 여행지 추천 JSON 생성 및 DB 캐싱 구현 |

---

## 2. Spring Boot 도메인형 패키지 구조 (`com.tripready` 기준)

백엔드 3명의 작업 폴더가 겹치지 않도록 도메인별로 분리했습니다.

```text
trip-ready/src/main/java/com/tripready
├── TripReadyApplication.java
│
├── global/                             # [공통 영역] 초기 세팅 후 팀 합의 하에만 수정
│   ├── config/                         # SecurityConfig(권한), RestClientConfig, SchedulingConfig
│   ├── exception/                      # 공통 에러 처리 (GlobalExceptionHandler, CustomException)
│   └── common/                         # 공통 응답 포맷, 날짜/문자열 유틸
│
└── domain/                             # [핵심 도메인 영역] 담당자별 독립 작업
    ├── member/                         # [BE 1] 회원가입, 로그인, 마이페이지(북마크·체크리스트·프로필)
    │   ├── controller/                 # MemberController, MyPageController
    │   ├── service/                    # MemberService, CustomUserDetailsService, MyPageService
    │   ├── repository/                 # UserRepository, BookmarkRepository, ChecklistRepository
    │   ├── entity/                     # User, Bookmark, Checklist
    │   └── dto/                        # SignupRequest, MyPageResponse 등
    │
    ├── notice/                         # [BE 1] 공지사항 별도 페이지 (CRUD·페이징·검색)
    │   ├── controller/                 # NoticeController
    │   ├── service/                    # NoticeService
    │   ├── repository/                 # NoticeRepository
    │   ├── entity/                     # Notice
    │   └── dto/                        # NoticeRequest, NoticeResponse
    │
    ├── admin/                          # [BE 1 주도 + BE 2·3 서비스 호출] 관리자 전용 페이지 (/admin)
    │   ├── controller/                 # AdminController (여행지·노선·회원·공지 관리, API 수동 실행)
    │   ├── service/                    # AdminService
    │   └── dto/                        # AdminCountryUpdateRequest 등
    │
    ├── travel/                         # [BE 2] 메인 검색, 핵심 6개 카드 조합, 통신 안내
    │   ├── controller/                 # TravelController (메인/결과 화면), TravelApiController (도시 동적 조회)
    │   ├── service/                    # TravelService (비자 기간 검증, 전체 대시보드 조립), TelecomService
    │   ├── repository/                 # CountryRepository, CityRepository, CountryTelecomRepository
    │   ├── entity/                     # Country, City, CountryTelecom
    │   └── dto/                        # TravelSearchRequest, TravelDashboardResponse, TelecomResponse
    │
    ├── briefing/                       # [BE 2 - 최종 단계] Gemini API 유의사항 브리핑 + 대체 여행지 추천
    │   ├── client/                     # GeminiClient
    │   ├── controller/                 # BriefingApiController (결과 화면 로딩 후 비동기 fetch 응답)
    │   ├── service/                    # BriefingService
    │   ├── repository/                 # BriefingCacheRepository
    │   ├── entity/                     # BriefingCache
    │   └── dto/                        # BriefingResponse, AlternativeCityDto
    │
    ├── airport/                        # [BE 3 - API 전담] 인천·한국공항공사 API 연동 및 취항 노선 적재
    │   ├── client/                     # IncheonAirportClient, KacAirportClient
    │   ├── service/                    # AirportRouteService, AirportSyncScheduler
    │   ├── repository/                 # AirportRouteRepository
    │   ├── entity/                     # AirportRoute
    │   └── dto/                        # AirportRouteResponse
    │
    ├── exchange/                       # [BE 3 - API 전담] 환율 API 캐싱 스케줄러 및 원화 환산 조회
    │   ├── client/                     # OpenErApiClient (또는 EximbankClient)
    │   ├── controller/                 # ExchangeApiController (조회 및 수동 동기화 테스트)
    │   ├── service/                    # ExchangeService, ExchangeScheduler
    │   ├── repository/                 # ExchangeRateRepository
    │   ├── entity/                     # ExchangeRate
    │   └── dto/                        # OpenErApiResponse, ExchangeRateResponse
    │
    └── mofa/                           # [BE 3 - API 전담(선택)] 외교부 API 3종 연동 배치
        ├── client/                     # MofaEntryClient, MofaBasicClient, MofaAlertClient
        └── service/                    # MofaSyncService

trip-ready/src/main/resources
├── templates/                          # [FE 전담] Thymeleaf HTML (페이지별 폴더 분리)
│   ├── layout/                         # header.html 등 공통 레이아웃
│   ├── travel/                         # maintravel.html (메인 검색 및 결과 대시보드)
│   ├── member/                         # login.html, signup.html, mypage.html
│   ├── notice/                         # list.html, detail.html
│   └── admin/                          # dashboard.html, travel-manage.html, notice-form.html, user-list.html
├── static/
│   ├── css/                            # common.css, travel.css, member.css, notice.css, admin.css
│   └── js/                             # city-dropdown.js, exchange-calc.js, ai-briefing.js
├── application.properties              # 공통 설정 (DB 주소, Thymeleaf, 파일 업로드 경로 등)
└── application-secret.properties       # 모든 API 키, DB 비밀번호 (.gitignore 필수 등록)
```

---

## 3. 데이터베이스 구조 (ERD 모식도 및 테이블 명세)

### 3-1. ERD 관계 모식도

```text
[users] (회원 + 관리자 통합)
  ├── 1 : N ──▶ [notices]          (관리자가 작성한 공지사항)
  ├── 1 : N ──▶ [bookmarks]        (회원이 저장한 여행지)
  └── 1 : N ──▶ [checklists]       (회원의 출국 준비 체크리스트)

[countries] (국가 마스터: 비자·입국서류·경보·기본정보)
  ├── 1 : 1 ──▶ [country_telecoms] (국가별 통신·eSIM·인터넷 규제)
  ├── N : 1 ──▶ [exchange_rates]   (통화코드로 연결되는 환율 캐시)
  └── 1 : N ──▶ [cities]           (방문 도시 마스터)
                  ├── 1 : N ──▶ [airport_routes]  (국내 공항별 취항 여부·비행시간)
                  ├── 1 : N ──▶ [briefing_caches] (AI 유의사항·대체여행지 JSON 캐시)
                  └── 1 : N ──▶ [bookmarks]       (북마크 참조 대상 도시)
```

### 3-2. 테이블별 핵심 컬럼 명세

| 테이블명 | 역할 | 핵심 컬럼 구성 | 비고 |
|---|---|---|---|
| **`users`** | 회원 및 관리자 계정 | `id(PK)`, `email(UK)`, `password`, **`nickname(UK)`**, **`profile_image`**, **`role`**, `enabled`, `created_at` | `preferred_airport` 제거 / **`nickname` 중복 방지(UK)** / **`profile_image`** 추가 / **`role`**(`USER`, `ADMIN`) 구분 |
| **`countries`** | 국가 핵심 여행 정보 | `id(PK)`, `country_code(UK)`, `country_name`, `currency_code`, `visa_free_days`, `visa_summary`, `entry_requirements`, `passport_validity_months`, `travel_alert_level`, `embassy_contact`, `language`, `time_diff_hours`, `voltage`, `updated_at` | 메인 6개 카드 중 4개 카드의 핵심 원천 데이터 |
| **`cities`** | 방문 도시 마스터 | `id(PK)`, `country_id(FK)`, `city_name`, `main_airport_code`, `main_airport_name`, `city_tags` | 검색 드롭다운 및 AI 프롬프트 컨텍스트용 |
| **`airport_routes`** | 국내 취항 공항 & 비행시간 | `id(PK)`, `city_id(FK)`, `dep_airport_code`, `dep_airport_name`, `arr_airport_code`, `is_direct`, `avg_flight_minutes`, `is_operating`, `last_confirmed_at` | `is_operating = true`인 노선만 화면 출력 |
| **`country_telecoms`** | 현지 통신·인터넷 안내 | `id(PK)`, `country_id(FK)`, `internet_restricted`, `esim_daily_price`, `roaming_summary`, `usim_summary`, `wifi_summary`, `telecom_tip` | 필터 버튼 없이 깔끔한 4종 비교 카드 출력용 |
| **`exchange_rates`** | 환율 캐시 | `currency_code(PK)`, `currency_name`, `base_unit(1 or 100)`, `krw_per_unit`, `source_updated_at`, `fetched_at` | 배치로 주기적 갱신, 화면은 DB만 조회 |
| **`briefing_caches`** | AI 브리핑 & 대체지 캐시 | `id(PK)`, `city_id(FK)`, `stay_category`, `precautions_json`, `alternatives_json`, `created_at` | 체류 기간 구간(`단기`/`중기`/`장기`)별 JSON 통째로 저장 |
| **`bookmarks`** | 마이페이지 저장 여행지 | `id(PK)`, `user_id(FK)`, `city_id(FK)`, `stay_days`, `created_at` | 결과 화면에서 `[내 여행 저장]` 클릭 시 적재 |
| **`checklists`** | 출국 준비 체크리스트 | `id(PK)`, `user_id(FK)`, `bookmark_id(FK)`, `item_title`, `is_checked` | 저장된 여행지별 준비물 관리 |
| **`notices`** | 공지사항 게시판 | `id(PK)`, `author_id(FK)`, `title`, `content`, `is_pinned`, `view_count`, `created_at`, `updated_at` | `is_pinned`로 중요 공지 상단 고정 |

---

## 4. 팀원별 역할 분담 (총 4명: FE 1명 + BE 3명)

| 담당자 | 담당 영역 | 담당 도메인 / 폴더 | 세부 작업 목록 |
|---|---|---|---|
| **프론트엔드 (FE 1명)** | 전체 화면 UI/UX & 인터랙션 | `templates/**`<br>`static/css/**`<br>`static/js/**` | • 공통 레이아웃(헤더·푸터) 및 메인 검색·결과 대시보드 화면 구현<br>• 로그인·회원가입·마이페이지(프로필 사진 표시 포함), 공지사항, 관리자 전용 화면 마크업<br>• JS 동적 기능: 도시 드롭다운, 간이 환율 계산기, AI 브리핑 비동기(`fetch`) 출력 |
| **백엔드 1 (BE 1)** | 회원·인증·공지·관리자 | `global/config`<br>`domain/member`<br>`domain/notice`<br>`domain/admin` | • Spring Security 세션 로그인·권한 제어(`USER` / `ADMIN`) 설정<br>• 회원가입(이메일·닉네임 중복체크, 암호화, 프로필 이미지 저장), 로그인, 마이페이지(북마크·체크리스트 CRUD)<br>• 공지사항 게시판 CRUD(페이징·검색·상단고정)<br>• 관리자 전용 페이지 CRUD 및 API 수동 실행 버튼 연결 |
| **백엔드 2 (BE 2)** | 메인 조회·통신 + **최종 Gemini AI** | `domain/travel`<br>`domain/briefing` *(최종 단계)* | • **[전반부]** 15~20개국 초기 마스터 데이터 정리 및 적재, 메인 검색 및 대시보드 DTO 조립(체류기간 vs 무비자 일수 자동 판정, 통신 안내)<br>• **[후반부/최종]** 모든 DB 데이터가 안정화된 뒤 Gemini API 연동, 프롬프트 구성, 규격 JSON 파싱 및 `briefing_caches` 캐싱 완성 |
| **백엔드 3 (BE 3)** | **외부 데이터 API 전담** (환율·공항·외교부) | `domain/exchange`<br>`domain/airport`<br>`domain/mofa` | • 공통 외부 API 호출 클라이언트(`RestClient`) 및 Fallback 방어 패턴 구축<br>• 환율 API(`open.er-api.com` 또는 수출입은행) 스케줄러 연동 및 DB 캐싱<br>• 인천·한국공항공사 API 연동(취항 공항 누적 갱신 배치)<br>• (여유 시) 외교부 API 3종 자동 갱신 배치 및 관리자용 수동 동기화 메서드 제공 |

---

## 5. 기능별 구현 방법 (핵심 원리)

### ① 외부 데이터 API 전담 파이프라인 (`BE 3`)
* **환율 API (택 1):**
  * **`open.er-api.com`:** 키 없이 `https://open.er-api.com/v6/latest/KRW`를 주기적(예: 3시간)으로 호출해 `baseUnit / rate` 역수 계산 후 원화 환산값을 `exchange_rates`에 저장합니다.
  * **한국수출입은행 API:** 신규 도메인(`oapi.koreaexim.go.kr`)으로 일 1회 호출하되, 주말·공휴일 빈 응답(`[]`) 시 기존 DB 값을 유지하는 방어 코드를 반드시 넣습니다.
* **이용 가능 공항 API (인천·한국공항공사 2종):**
  * 인천공항(`ICN`)은 인천국제공항공사 API, 지방공항(`GMP`, `PUS`, `CJJ`, `TAE`, `CJU`)은 한국공항공사 API로 분리 호출합니다.
  * 주 2~3회 노선 누락을 막기 위해 매일 스케줄러로 운항이 포착된 `(출발공항, 도착공항)` 쌍의 `is_operating = true`, `last_confirmed_at = NOW()`를 누적 갱신합니다.
* **외교부 API 3종 (선택):**
  * 초기에는 마스터 DB로 서비스하고, 환율·공항 배치가 끝난 뒤 여유가 있을 때 입국허가요건·기본정보·여행경보 갱신 배치를 추가합니다.

### ② 메인 여행 정보 조회 & 통신 안내 (`BE 2` + `FE`)
* **대시보드 조립:** `TravelService`는 `countries`, `cities`, `country_telecoms`와 BE 3이 채워둔 `airport_routes`, `exchange_rates`를 DB에서 한 번에 조합해 화면에 넘깁니다.
* **체류 기간 자동 검증:** `visa_free_days`와 사용자 입력 `체류 기간`을 비교해 무비자 가능 여부 배지를 동적으로 띄웁니다.
* **통신 안내:** 불필요한 인원 필터 버튼 없이 `체류일수 × 1일 eSIM 단가`로 예상 비용을 계산해 eSIM·로밍·유심·포켓 와이파이 4종 비교 카드를 깔끔하게 출력합니다.

### ③ 회원·공지사항·관리자 전용 페이지 (`BE 1` + `FE`)
* **회원/인증:** Spring Security 세션 로그인으로 `/login`, `/signup`, `/mypage`를 분리 구현하며, `users.role` 컬럼으로 일반 회원(`ROLE_USER`)과 관리자(`ROLE_ADMIN`)를 구분합니다. 회원가입 시 `email`과 `nickname` 중복 검사를 수행하며, `profile_image`는 기본 이미지 또는 업로드 경로를 저장합니다.
* **공지사항 (`/notices`):** 목록(페이징·검색), 상세 보기, 관리자 전용 작성·수정·삭제(`is_pinned` 상단 고정)를 구현합니다.
* **관리자 페이지 (`/admin`):** 여행지·노선 수정 폼, 회원 목록 조회, 그리고 BE 3이 만든 `[환율 갱신 / 공항 동기화]`와 BE 2가 만든 `[AI 캐시 삭제]` 메서드를 버튼으로 연결합니다.

### ④ AI 유의사항 브리핑 & 대체 여행지 추천 (`BE 2` + `FE` — 최종 단계)
* **비동기 로딩:** 결과 화면 로딩 시 상단 6개 카드와 통신 안내는 DB에서 즉시 출력하고, 하단 AI 영역은 로딩 표시를 띄운 뒤 JS `fetch('/api/briefing?cityId=...&days=...')`로 비동기 호출합니다.
* **규격화된 JSON 응답:** Gemini API의 JSON 출력 모드(`responseMimeType: "application/json"`)를 사용해 `tags`, `precautions`, `alternatives`(우리 DB 도시 한정)를 규격화된 JSON으로 받아 `briefing_caches` 테이블에 캐싱합니다.

---

## 6. 단계별 조립 설명서 (진행 순서 로드맵)

### Step 1. 설계 확정 및 공동 세팅
1. 1차 대상 **대표 국가 15~20개국 및 도시 목록**을 확정합니다.
2. `com.tripready` 도메인형 패키지 뼈대, `application.properties`, `application-secret.properties`(`.gitignore` 필수)를 세팅하고 MySQL 테이블을 생성합니다.
3. FE와 BE가 **화면 URL 목록**과 **JSON 응답 필드명**을 문서 한 장으로 합의합니다.

### Step 2. DB 기반 핵심 서비스 완성 (AI 제외, 더미 데이터로 전체 연결)
* **FE:** 메인/결과, 로그인/회원가입/마이페이지, 공지사항, 관리자 HTML/CSS 완성. (하단 AI 영역은 임시 목업 데이터로 디자인만 완성)
* **BE 1:** Security 설정, 회원가입·로그인(`nickname` 중복검사, `profile_image` 반영), 공지사항 CRUD 완성.
* **BE 2:** 15~20개국 시드 데이터 적재 및 메인 검색 → 결과 대시보드 조회(6개 카드 + 통신 안내) 완성.
* **BE 3:** 환율 API 스케줄러 연동 완료 → 실제 환율이 DB에 쌓이고 화면 간이 계산기가 동작하도록 연결.

### Step 3. 외부 API 고도화 & 마이페이지/관리자 조립
* **BE 3:** 인천·한국공항공사 API 연동(취항 공항 누적 갱신 배치) 완료 및 (여유 시) 외교부 API 3종 배치 연동.
* **BE 1 + FE:** 마이페이지(북마크·체크리스트 CRUD) 및 관리자 페이지(`/admin`) 완성. BE 3의 환율/공항 수동 동기화 버튼을 관리자 화면에 연결.

### Step 4. 최종 단계 — Gemini API 브리핑 & 대체 여행지 장착
* **BE 2 + FE:** `briefing` 도메인 구현(DB 컨텍스트 조합 → Gemini JSON 응답 → `briefing_caches` 저장) 후 FE의 임시 목업 데이터를 실제 `/api/briefing` 비동기 `fetch` 호출로 교체하고, 대체 여행지 클릭 시 조회 페이지 이동 링크를 연결합니다.
* **BE 1 + BE 2:** 관리자 페이지에 `[AI 브리핑 캐시 삭제]` 버튼을 연결합니다.

### Step 5. 예외 방어 및 최종 발표 점검
1. 비로그인 상태에서 `/mypage`, `/admin` 접근 차단 확인.
2. 환율·공항 API 빈 응답/오류 시 기존 DB 값으로 화면이 정상 유지되는지 확인.
3. 무비자 기간 초과 입력 시 비자 필요 경고 배지 출력 확인.
4. Gemini API 첫 호출 시 로딩 표시 및 두 번째 호출 시 DB 캐시 즉시 응답 확인.