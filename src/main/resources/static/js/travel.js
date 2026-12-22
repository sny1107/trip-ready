/**
 * travel.js
 * 메인 여행 정보 페이지 UI 인터랙션 및 임시 더미 데이터 렌더링
 */

/* ============================================================================
 * [DUMMY DATA - 임시 더미 데이터 시작]
 * ※ 프로젝트 백엔드 API / DB 연동이 완료되면 아래 DUMMY_TRAVEL_DATA 블록은
 *    삭제하고 실제 서버 응답(fetch 또는 Thymeleaf 모델)으로 교체하세요.
 * ============================================================================ */
const DUMMY_TRAVEL_DATA = {
    illit: {
        countryName: '아일릿 국',
        flag: '✨',
        cities: {
            magnetic: {
                cityName: '마그네틱 시티',
                badges: [
                    { type: 'green', text: '✓ 무비자 가능 (최대 90일)' },
                    { type: 'green', text: '✓ 외교부 여행경보: 안전 (경보 없음)' },
                    { type: 'amber', text: '⚠ 여권 유효기간 6개월 이상 필수' }
                ],
                visa: {
                    headline: '무비자 입국 가능 (최대 90일)',
                    detail: (days) => `${days}일 일정은 비자 불필요 · 관광 및 단기 체류 목적 무비자 90일 허용 (취업/영리 활동 불가)`
                },
                documents: [
                    '<strong>Visit ILLIT Web (아일릿 입국포털) 사전 등록 권장 (검역·입국심사·세관)</strong>',
                    '여권 유효기간 6개월 이상 권장 · 왕복 또는 제3국행 항공권 소지 필수'
                ],
                exchange: [
                    '<strong>아일릿 글릿 (GLT, ✦)</strong>',
                    '100 GLT = 약 950원 (최근 90일 평균 수준 · 안정세 유지)',
                    '[간이 계산기] 1,000 GLT ≈ 약 9,500원 · 트래블로그, 트래블월렛 등 현지 카드 결제 활발'
                ],
                airport: [
                    '<strong>도착 공항: 원희 국제공항 (WHI)</strong>',
                    '인천 (ICN) 직항 · 약 1시간 50분 | 김해 (PUS) 직항 · 약 1시간 30분',
                    '청주 (CJJ) 직항 · 약 1시간 40분 | 대구 (TAE) 직항 · 약 1시간 35분'
                ],
                safety: [
                    '<strong>경보 없음 (전 지역 안전)</strong>',
                    '주아일릿 대한민국 대사관: +88-1-6213-1401',
                    '외교부 영사콜센터: +82-2-3210-0404'
                ],
                basic: [
                    '<strong>공용어: 아일릿어, 영어 (주요 관광지 한국어 표기 양호)</strong>',
                    '시차: 한국과 시차 없음 (GMT+9)',
                    '전압: 220V, 60Hz (한국 전자기기 그대로 사용 가능)'
                ],
                telecom: {
                    esimPricePerDay: 1400,
                    usimPickup: '현지 통신사 망 직접 접속 · 원희 국제공항 또는 국내 사전 수령 가능 · 한국 번호 수신 불가',
                    tip: '원희 국제공항 및 주요 역 무료 Wi-Fi 제공 · 마그네틱 패스 카드 Apple Pay 등록 가능'
                },
                briefing: {
                    tags: ['#교통·패스', '#공항이동', '#안전·긴급', '#결제·환전'],
                    items: [
                        '1. 🚄 <strong>마그네틱 주유패스 및 교통패스 사전 구매 권장:</strong> 현장 매표소 대기 시간 단축, 공항철도 및 시내 노선 환승 구분 주의',
                        '2. 🚌 <strong>원희 국제공항 리무진 및 공항철도 막차 시간 확인:</strong> 심야 도착 시 택시 할증 구간 확인 및 사전 픽업 예약 권장',
                        '3. ⚠️ <strong>기상 및 긴급 상황 시 대피 요령 숙지:</strong> 현지 안내 방송 경청, 긴급 안전 앱(Safety Tips) 설치 권장',
                        '4. 💳 <strong>카드 결제 및 소액 현금 준비:</strong> 주요 상권은 카드 결제가 보편화되어 있으나 야시장·노점 이용 시 소액 현금 지참 추천'
                    ],
                    meta: '데이터 기준일: 2026-12-15 | 출처: 외교부 해외안전여행 · 한국수출입은행'
                },
                alternatives: [
                    { country: 'illit', city: 'cherish', label: '아일릿 국 체리쉬 타운 ✨' },
                    { country: 'japan', city: 'osaka', label: '일본 오사카 🇯🇵' }
                ]
            },
            cherish: {
                cityName: '체리쉬 타운',
                badges: [
                    { type: 'green', text: '✓ 무비자 가능 (최대 90일)' },
                    { type: 'green', text: '✓ 외교부 여행경보: 안전 (경보 없음)' },
                    { type: 'amber', text: '⚠ 여권 유효기간 6개월 이상 필수' }
                ],
                visa: {
                    headline: '무비자 입국 가능 (최대 90일)',
                    detail: (days) => `${days}일 일정은 비자 불필요 · 관광 및 단기 체류 목적 무비자 90일 허용`
                },
                documents: [
                    '<strong>Visit ILLIT Web (아일릿 입국포털) 사전 등록 권장</strong>',
                    '여권 유효기간 6개월 이상 권장 · 왕복 항공권 및 숙소 바우처 지참'
                ],
                exchange: [
                    '<strong>아일릿 글릿 (GLT, ✦)</strong>',
                    '100 GLT = 약 950원 (최근 90일 평균 수준 · 안정세 유지)',
                    '[간이 계산기] 1,000 GLT ≈ 약 9,500원 · 모바일 간편결제 및 카드 결제 원활'
                ],
                airport: [
                    '<strong>도착 공항: 원희 국제공항 (WHI)</strong>',
                    '원희 국제공항에서 고속열차로 약 35분 소요',
                    '인천 (ICN) 직항 · 약 1시간 50분 | 김해 (PUS) 직항 · 약 1시간 30분'
                ],
                safety: [
                    '<strong>경보 없음 (전 지역 안전)</strong>',
                    '주아일릿 대한민국 대사관: +88-1-6213-1401',
                    '외교부 영사콜센터: +82-2-3210-0404'
                ],
                basic: [
                    '<strong>공용어: 아일릿어, 영어 (관광 안내소 한국어 지원)</strong>',
                    '시차: 한국과 시차 없음 (GMT+9)',
                    '전압: 220V, 60Hz (한국 전자기기 그대로 사용 가능)'
                ],
                telecom: {
                    esimPricePerDay: 1400,
                    usimPickup: '현지 통신사 망 직접 접속 · 원희 국제공항 1층 수령 부스 이용 가능 · 한국 번호 수신 불가',
                    tip: '체리쉬 타운 해안 산책로 및 카페 거리 무료 Wi-Fi 지원'
                },
                briefing: {
                    tags: ['#해안산책', '#고속열차', '#날씨변동', '#소액현금'],
                    items: [
                        '1. 🚆 <strong>원희 국제공항 → 체리쉬 타운 고속열차 사전 예매 권장:</strong> 주말 및 성수기 좌석 매진 빈번',
                        '2. 🧥 <strong>해안가 일교차 주의:</strong> 저녁 시간대 바닷바람이 강해 얇은 겉옷 지참 추천',
                        '3. ⚠️ <strong>안전 안내 앱 설치:</strong> 외교부 해외안전여행 앱으로 현지 긴급 알림 수신 권장',
                        '4. 🛍️ <strong>로컬 마켓 영업시간 확인:</strong> 일부 소규모 상점은 수요일 정기 휴무'
                    ],
                    meta: '데이터 기준일: 2026-12-15 | 출처: 외교부 해외안전여행 · 한국수출입은행'
                },
                alternatives: [
                    { country: 'illit', city: 'magnetic', label: '아일릿 국 마그네틱 시티 ✨' },
                    { country: 'japan', city: 'osaka', label: '일본 오사카 🇯🇵' }
                ]
            }
        }
    },
    japan: {
        countryName: '일본',
        flag: '🇯🇵',
        cities: {
            osaka: {
                cityName: '오사카',
                badges: [
                    { type: 'green', text: '✓ 무비자 가능 (최대 90일)' },
                    { type: 'green', text: '✓ 외교부 여행경보: 안전 (경보 없음)' },
                    { type: 'amber', text: '⚠ 여권 유효기간 6개월 이상 필수' }
                ],
                visa: {
                    headline: '무비자 입국 가능 (최대 90일)',
                    detail: (days) => `${days}일 일정은 비자 불필요 · 관광 및 단기 체류 목적 무비자 90일 허용 (취업/영리 활동 불가)`
                },
                documents: [
                    '<strong>Visit Japan Web (비짓재팬웹) 사전 등록 권장 (검역·입국심사·세관)</strong>',
                    '여권 유효기간 6개월 이상 권장 · 왕복 또는 제3국행 항공권 소지 필수'
                ],
                exchange: [
                    '<strong>일본 엔 (JPY, ¥)</strong>',
                    '100 JPY = 약 912원 (최근 90일 평균 수준 · 엔저 유지)',
                    '[간이 계산기] 1,000 JPY ≈ 약 9,120원 · 트래블로그, 트래블월렛 등 현지 카드 결제 활발'
                ],
                airport: [
                    '<strong>도착 공항: 간사이 국제공항 (KIX)</strong>',
                    '인천 (ICN) 직항 · 약 1시간 50분 | 김해 (PUS) 직항 · 약 1시간 30분',
                    '청주 (CJJ) 직항 · 약 1시간 40분 | 대구 (TAE) 직항 · 약 1시간 35분'
                ],
                safety: [
                    '<strong>경보 없음 (전 지역 안전)</strong>',
                    '주오사카 대한민국 총영사관: +81-6-6213-1401',
                    '외교부 영사콜센터: +82-2-3210-0404'
                ],
                basic: [
                    '<strong>공용어: 일본어 (주요 관광지 한국어 표기 양호)</strong>',
                    '시차: 한국과 시차 없음 (GMT+9)',
                    '전압: 110V, 50/60Hz (11자 돼지코 플러그 필수)'
                ],
                telecom: {
                    esimPricePerDay: 1400,
                    usimPickup: '현지 통신사 망 직접 접속 · 간사이 공항 또는 국내 사전 수령 가능 · 한국 번호 수신 불가',
                    tip: '오사카 지하철 및 주요 역 무료 Wi-Fi 제공 · 이코카(ICOCA) 카드 Apple Pay 등록 가능'
                },
                briefing: {
                    tags: ['#교통·패스', '#110V돼지코', '#지진·재난', '#동전지갑'],
                    items: [
                        '1. 🚄 <strong>오사카 주유패스 및 교통패스 사전 구매 권장:</strong> 현장 매표소 대기 시간 단축, JR 및 사철 환승 구분 주의',
                        '2. 🔌 <strong>110V 전용 변환 플러그(돼지코) 필수 지참:</strong> 고데기 등 한국 220V 전용 기기는 정격 전압 확인 요망',
                        '3. ⚠️ <strong>지진 및 재난 발생 시 대피 요령 숙지:</strong> 현지 재해 발생 시 안내 방송 경청, 긴급 재난 안전 앱(Safety Tips) 설치 권장',
                        '4. 💴 <strong>동전 단위 및 현금 결제:</strong> 1엔, 5엔, 10엔, 50엔, 100엔, 500엔 등 동전 사용이 잦으므로 전용 동전지갑 지참 추천'
                    ],
                    meta: '데이터 기준일: 2026-12-15 | 출처: 외교부 해외안전여행 · 한국수출입은행'
                },
                alternatives: [
                    { country: 'illit', city: 'magnetic', label: '아일릿 국 마그네틱 시티 ✨' },
                    { country: 'illit', city: 'cherish', label: '아일릿 국 체리쉬 타운 ✨' }
                ]
            }
        }
    }
};

// 통신 필터 탭 -> 추천 카드 매핑 [DUMMY DATA]
const TELECOM_FILTER_MAP = {
    solo: { key: 'esim', label: 'eSIM' },
    group: { key: 'wifi', label: '포켓 와이파이' },
    sms: { key: 'roaming', label: '통신사 로밍' }
};
/* ============================================================================
 * [DUMMY DATA - 임시 더미 데이터 끝]
 * ============================================================================ */

document.addEventListener('DOMContentLoaded', () => {
    const countrySelect = document.getElementById('countrySelect');
    const citySelect = document.getElementById('citySelect');
    const stayDaysInput = document.getElementById('stayDaysInput');
    const searchForm = document.getElementById('travelSearchForm');
    const filterTabs = document.querySelectorAll('.filter-tab');
    const telecomOptions = document.querySelectorAll('.telecom-option');

    let currentFilter = 'solo';

    // 국가 선택 변경 시 도시 목록 갱신
    function populateCities(countryKey, preferredCityKey) {
        const countryData = DUMMY_TRAVEL_DATA[countryKey];
        if (!countryData) return;

        citySelect.innerHTML = '';
        const cityKeys = Object.keys(countryData.cities);

        cityKeys.forEach((key) => {
            const option = document.createElement('option');
            option.value = key;
            option.textContent = countryData.cities[key].cityName;
            citySelect.appendChild(option);
        });

        if (preferredCityKey && countryData.cities[preferredCityKey]) {
            citySelect.value = preferredCityKey;
        }
    }

    // 선택된 여행지 정보 화면 렌더링
    function renderTravelInfo(countryKey, cityKey, stayDays) {
        const country = DUMMY_TRAVEL_DATA[countryKey];
        if (!country) return;
        const city = country.cities[cityKey] || Object.values(country.cities)[0];
        if (!city) return;

        const days = Math.max(1, Math.min(90, parseInt(stayDays, 10) || 4));
        stayDaysInput.value = days;

        // 1. 요약 배너
        document.getElementById('summaryTitle').textContent = `${country.countryName} ${city.cityName}`;
        document.getElementById('summaryFlag').textContent = country.flag;
        document.getElementById('summarySubtitle').textContent = `${days}일 일정 · 대한민국 일반여권 기준 (한국 출발)`;

        const badgesEl = document.getElementById('summaryBadges');
        badgesEl.innerHTML = city.badges
            .map((b) => `<span class="status-badge status-badge--${b.type}">${b.text}</span>`)
            .join('');

        // 2. 항목별 핵심 안내 6개 카드
        document.getElementById('infoVisa').innerHTML = `
            <p class="info-line"><strong>${city.visa.headline}</strong></p>
            <p class="info-line">${city.visa.detail(days)}</p>
        `;

        document.getElementById('infoDocuments').innerHTML = city.documents
            .map((line) => `<p class="info-line">${line}</p>`)
            .join('');

        document.getElementById('infoExchange').innerHTML = city.exchange
            .map((line) => `<p class="info-line">${line}</p>`)
            .join('');

        document.getElementById('infoAirport').innerHTML = city.airport
            .map((line) => `<p class="info-line">${line}</p>`)
            .join('');

        document.getElementById('infoSafety').innerHTML = city.safety
            .map((line) => `<p class="info-line">${line}</p>`)
            .join('');

        document.getElementById('infoBasic').innerHTML = city.basic
            .map((line) => `<p class="info-line">${line}</p>`)
            .join('');

        // 3. 통신 안내
        const estimatedPrice = (city.telecom.esimPricePerDay * days).toLocaleString('ko-KR');
        document.getElementById('telecomEsimSummary').textContent =
            `QR 개통 · 유심 교체 불필요 · 예상 약 ${estimatedPrice}원~`;
        document.getElementById('telecomUsimDesc').textContent = city.telecom.usimPickup;
        document.getElementById('telecomTip').innerHTML = `💡 <strong>통신 팁:</strong> ${city.telecom.tip}`;
        updateTelecomRecommendation(currentFilter, days, estimatedPrice);

        // 4. AI 브리핑 유의사항
        document.getElementById('briefingTitle').textContent =
            `💡 ${city.cityName} 여행 시 꼭 확인해야 할 유의사항 (AI 브리핑 · 외교부 안전 정보 기반)`;
        document.getElementById('briefingTags').innerHTML = city.briefing.tags
            .map((tag) => `<span class="briefing-tag">${tag}</span>`)
            .join('');
        document.getElementById('briefingList').innerHTML = city.briefing.items
            .map((item) => `<li class="briefing-item">${item}</li>`)
            .join('');
        document.getElementById('briefingMeta').textContent = city.briefing.meta;

        // 5. 대체 여행지 추천
        const altListEl = document.getElementById('alternativeList');
        altListEl.innerHTML = city.alternatives
            .map((alt, idx) => {
                const sep = idx > 0 ? '<span class="alternative-sep">|</span>' : '';
                return `${sep}<button type="button" class="alternative-btn" data-country="${alt.country}" data-city="${alt.city}">${alt.label}</button>`;
            })
            .join('');
    }

    // 통신 필터 탭 클릭 시 추천 카드 하이라이트
    function updateTelecomRecommendation(filterKey, days, estimatedPrice) {
        currentFilter = filterKey;
        const target = TELECOM_FILTER_MAP[filterKey] || TELECOM_FILTER_MAP.solo;

        filterTabs.forEach((tab) => {
            tab.classList.toggle('is-active', tab.dataset.filter === filterKey);
        });

        telecomOptions.forEach((card) => {
            card.classList.toggle('is-recommended', card.dataset.telecom === target.key);
        });

        const pill = document.getElementById('telecomRecommendPill');
        if (target.key === 'esim') {
            pill.textContent = `📱 ${days}일 일정 추천: eSIM (예상 약 ${estimatedPrice}원~)`;
        } else if (target.key === 'wifi') {
            pill.textContent = `📶 ${days}일 일정 추천: 포켓 와이파이 (3인 이상 유리)`;
        } else {
            pill.textContent = `📡 ${days}일 일정 추천: 통신사 로밍 (한국 번호 유지)`;
        }
    }

    // 이벤트 바인딩
    countrySelect.addEventListener('change', () => {
        populateCities(countrySelect.value);
    });

    searchForm.addEventListener('submit', (e) => {
        e.preventDefault();
        renderTravelInfo(countrySelect.value, citySelect.value, stayDaysInput.value);
    });

    filterTabs.forEach((tab) => {
        tab.addEventListener('click', () => {
            const days = Math.max(1, parseInt(stayDaysInput.value, 10) || 4);
            const country = DUMMY_TRAVEL_DATA[countrySelect.value];
            const city = country?.cities[citySelect.value];
            const price = ((city?.telecom.esimPricePerDay || 1400) * days).toLocaleString('ko-KR');
            updateTelecomRecommendation(tab.dataset.filter, days, price);
        });
    });

    // 통신 카드 직접 클릭 시 강조 전환
    telecomOptions.forEach((card) => {
        card.addEventListener('click', () => {
            telecomOptions.forEach((c) => c.classList.remove('is-recommended'));
            card.classList.add('is-recommended');
        });
    });

    // 하단 대체 여행지 클릭 시 해당 여행지로 즉시 전환
    document.getElementById('alternativeList').addEventListener('click', (e) => {
        const btn = e.target.closest('.alternative-btn');
        if (!btn) return;
        const { country, city } = btn.dataset;
        countrySelect.value = country;
        populateCities(country, city);
        renderTravelInfo(country, city, stayDaysInput.value);
        window.scrollTo({ top: 0, behavior: 'smooth' });
    });

    // 초기 렌더링 (기본값: 아일릿 국 / 마그네틱 시티 / 4일)
    populateCities(countrySelect.value, citySelect.value);
    renderTravelInfo(countrySelect.value, citySelect.value, stayDaysInput.value);
});
