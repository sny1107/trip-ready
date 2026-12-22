/**
 * travel-core.js
 * DB 기반 국가/도시 드롭다운 로드 및 여행 정보 조회(요약 배너 + 핵심 안내 6개 카드 + 통신 안내) 렌더링
 * ※ 통신 안내 아래 블록(AI 브리핑, 대체 여행지 추천)은 추후 구현 예정이므로 건드리지 않고 빈 상태로 유지
 */

document.addEventListener('DOMContentLoaded', () => {
    const countrySelect = document.getElementById('countrySelect');
    const citySelect = document.getElementById('citySelect');
    const stayDaysInput = document.getElementById('stayDaysInput');
    const searchForm = document.getElementById('travelSearchForm');
    const searchBtn = searchForm ? searchForm.querySelector('.btn-search') : null;

    // 로그인 여부 (maintravel.html 의 data-logged-in). 비로그인이면 조회·탭 클릭 시 로그인 화면으로 이동
    const isLoggedIn = searchForm ? searchForm.dataset.loggedIn === 'true' : false;
    const goToLogin = () => { window.location.href = '/login'; };

    const summaryCard = document.querySelector('.summary-card');
    const filterTabs = document.querySelectorAll('.filter-tab');
    const telecomOptions = document.querySelectorAll('.telecom-option');

    const CURRENCY_SYMBOLS = {
        USD: '$',
        JPY: '¥',
        VND: '₫',
        THB: '฿',
        TWD: 'NT$',
        HKD: 'HK$',
        SGD: 'S$',
        PHP: '₱',
        IDR: 'Rp',
        EUR: '€',
        GBP: '£',
        AUD: 'A$',
        CNY: '¥',
        CHF: 'CHF',
        CAD: 'C$'
    };

    const TELECOM_FILTER_MAP = {
        solo: 'esim',
        group: 'wifi',
        sms: 'roaming'
    };

    let currentFilter = 'solo';
    let lastQueriedData = null;

    function escapeHtml(value) {
        if (value === null || value === undefined) return '';
        return String(value)
            .replace(/\s*(?:\\r\\n|\\n|\\r|\r\n|\n|\r)+\s*/g, ' / ')
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    }

    function countryCodeToFlag(countryCode) {
        if (!countryCode || !/^[A-Za-z]{2}$/.test(countryCode)) {
            return '';
        }
        return countryCode
            .toUpperCase()
            .replace(/./g, (ch) => String.fromCodePoint(127397 + ch.charCodeAt(0)));
    }

    // 결과 영역(요약·항목별 정보·통신·AI 브리핑·대체 여행지) 보이기/숨기기
    function toggleResultSections(show) {
        document.querySelectorAll('.result-section').forEach((el) => {
            el.classList.toggle('result-hidden', !show);
        });
    }

    function showSummaryStatus(title, subtitle, isError = false) {
        if (summaryCard) {
            summaryCard.classList.toggle('is-error', isError);
            summaryCard.classList.remove('result-hidden'); // 안내·오류 문구는 조회 전에도 보이게
        }
        document.getElementById('summaryTitle').textContent = title;
        document.getElementById('summaryFlag').textContent = '';
        document.getElementById('summarySubtitle').textContent = subtitle;
        document.getElementById('summaryBadges').innerHTML = '';
    }

    function clearErrorBannerIfNeeded() {
        if (!summaryCard || !summaryCard.classList.contains('is-error')) {
            return;
        }
        if (lastQueriedData) {
            summaryCard.classList.remove('is-error');
            renderSummary(lastQueriedData);
        } else {
            showSummaryStatus(
                '여행지를 선택해 주세요',
                '방문 국가, 방문 도시, 체류 기간을 선택한 뒤 [여행 정보 조회] 버튼을 눌러주세요.',
                false
            );
            summaryCard.classList.add('result-hidden'); // 아직 조회 전이면 요약 카드도 다시 숨김
        }
    }

    function setLoading(isLoading) {
        if (!searchBtn) return;
        searchBtn.disabled = isLoading;
    }

    async function extractErrorMessage(response, fallbackMsg) {
        try {
            const body = await response.json();
            if (body && body.message) {
                return body.message;
            }
        } catch (_) {
            // JSON 파싱 실패 시 기본 메시지 반환
        }
        return fallbackMsg;
    }

    /**
     * 1. DB에 저장된 전체 국가 목록 로드
     */
    async function loadCountries() {
        countrySelect.innerHTML = '<option value="">국가 불러오는 중...</option>';
        citySelect.innerHTML = '<option value="">국가를 먼저 선택하세요</option>';
        citySelect.disabled = true;

        try {
            const response = await fetch('/api/travel/countries');
            if (!response.ok) {
                const msg = await extractErrorMessage(response, '국가 목록을 불러오지 못했습니다.');
                throw new Error(msg);
            }
            const countries = await response.json();

            if (!Array.isArray(countries) || countries.length === 0) {
                countrySelect.innerHTML = '<option value="">등록된 국가 없음</option>';
                showSummaryStatus('등록된 국가 데이터가 없습니다', 'DB의 countries 테이블에 국가 정보를 먼저 등록해 주세요.', true);
                return;
            }

            // 한글 가나다순(ㄱㄴㄷㄹ) 정렬
            const sortedCountries = [...countries].sort((a, b) =>
                (a.countryName || '').localeCompare(b.countryName || '', 'ko')
            );

            countrySelect.innerHTML = '<option value="">방문 국가 선택</option>';
            sortedCountries.forEach((country) => {
                const option = document.createElement('option');
                option.value = country.countryCode;
                const flag = countryCodeToFlag(country.countryCode);
                option.textContent = flag ? `${country.countryName} ${flag}` : country.countryName;
                countrySelect.appendChild(option);
            });
        } catch (error) {
            countrySelect.innerHTML = '<option value="">국가 로드 실패</option>';
            showSummaryStatus('국가 목록을 불러오지 못했습니다', error.message || '서버 연결 상태를 확인해 주세요.', true);
        }
    }

    /**
     * 2. 선택한 국가의 DB 도시 목록 로드 (@Transactional 적용된 /api/travel/core/cities 호출)
     */
    async function loadCitiesByCountry(countryCode) {
        if (!countryCode) {
            citySelect.innerHTML = '<option value="">국가를 먼저 선택하세요</option>';
            citySelect.disabled = true;
            clearErrorBannerIfNeeded();
            return;
        }

        citySelect.innerHTML = '<option value="">도시 불러오는 중...</option>';
        citySelect.disabled = true;

        try {
            const response = await fetch(`/api/travel/core/cities?countryCode=${encodeURIComponent(countryCode)}`);
            if (!response.ok) {
                const msg = await extractErrorMessage(response, '도시 목록을 불러오지 못했습니다.');
                throw new Error(msg);
            }
            const cities = await response.json();

            if (!Array.isArray(cities) || cities.length === 0) {
                citySelect.innerHTML = '<option value="">등록된 도시 없음</option>';
                citySelect.disabled = true;
                showSummaryStatus(
                    '선택한 국가에 등록된 도시가 없습니다',
                    'DB의 cities 테이블에 해당 국가의 도시 데이터가 등록되어 있는지 확인해 주세요.',
                    false
                );
                return;
            }

            citySelect.innerHTML = '';
            cities.forEach((city) => {
                const option = document.createElement('option');
                option.value = city.cityId;
                option.textContent = city.cityName;
                citySelect.appendChild(option);
            });
            citySelect.disabled = false;
            clearErrorBannerIfNeeded();
        } catch (error) {
            citySelect.innerHTML = '<option value="">도시 로드 실패</option>';
            citySelect.disabled = true;
            showSummaryStatus('도시 목록을 불러오지 못했습니다', error.message || '잠시 후 다시 시도해 주세요.', true);
        }
    }

    /**
     * 3. 여행 정보 조회 API 호출 및 렌더링
     */
    async function fetchAndRenderTravelInfo() {
        const countryCode = countrySelect.value;
        const cityId = citySelect.value;
        const stayDays = parseInt(stayDaysInput.value, 10);

        if (!countryCode) {
            showSummaryStatus('방문 국가를 선택해 주세요', '상단 검색 바에서 방문 국가와 도시를 선택한 뒤 [여행 정보 조회] 버튼을 눌러주세요.');
            countrySelect.focus();
            return;
        }
        if (!cityId) {
            showSummaryStatus('방문 도시를 선택해 주세요', '선택한 국가에 등록된 도시를 확인해 주세요.');
            citySelect.focus();
            return;
        }
        if (Number.isNaN(stayDays) || stayDays < 1 || stayDays > 365) {
            showSummaryStatus('체류 기간을 확인해 주세요', '체류 기간은 1일 이상 365일 이하 숫자로 입력해 주세요.', true);
            stayDaysInput.focus();
            return;
        }

        setLoading(true);
        try {
            const params = new URLSearchParams({
                countryCode,
                cityId,
                stayDays: String(stayDays)
            });
            const response = await fetch(`/api/travel/info?${params.toString()}`);

            // 로그인이 풀린 상태(세션 만료 등)면 서버가 401 → 로그인 화면으로
            if (response.status === 401) {
                goToLogin();
                return;
            }

            if (!response.ok) {
                const msg = await extractErrorMessage(response, '여행 정보를 조회하지 못했습니다.');
                throw new Error(msg);
            }

            const data = await response.json();
            lastQueriedData = data;
            if (summaryCard) {
                summaryCard.classList.remove('is-error');
            }

            renderSummary(data);
            renderCoreCards(data);
            renderTelecomSection(data);
            toggleResultSections(true);   // 조회 성공 → 결과 영역 보이기

            // [AI 브리핑] 하단 유의사항·대체 여행지는 별도로 비동기 로딩 (ai-briefing.js)
            window.loadBriefing?.(cityId, stayDays, data.cityName);
        } catch (error) {
            toggleResultSections(false);  // 실패 → 결과 영역 다시 숨기기
            showSummaryStatus('여행 정보 조회에 실패했습니다', error.message || '잠시 후 다시 시도해 주세요.', true);
        } finally {
            setLoading(false);
        }
    }

    function renderSummary(data) {
        document.getElementById('summaryTitle').textContent = `${data.countryName} ${data.cityName}`;
        document.getElementById('summaryFlag').textContent = countryCodeToFlag(data.countryCode);
        document.getElementById('summarySubtitle').textContent =
            `${data.stayDays}일 일정 · 대한민국 일반여권 기준 (한국 출발)`;

        const visaBadgeClass = data.visaEntry.visaRequired ? 'status-badge--red' : 'status-badge--green';
        const visaIcon = data.visaEntry.visaRequired ? '⚠' : '✓';

        const alertBadgeClass = data.travelAlert.safe ? 'status-badge--green' : 'status-badge--red';
        const alertIcon = data.travelAlert.safe ? '✓' : '⚠';

        const badgesEl = document.getElementById('summaryBadges');
        badgesEl.innerHTML = `
            <span class="status-badge ${visaBadgeClass}">${visaIcon} ${escapeHtml(data.visaEntry.visaBadgeText)}</span>
            <span class="status-badge ${alertBadgeClass}">${alertIcon} 외교부 ${escapeHtml(data.travelAlert.alertBadgeText)}</span>
            <span class="status-badge status-badge--amber">⚠ ${escapeHtml(data.visaEntry.passportBadgeText)}</span>
        `;
    }

    function renderCoreCards(data) {
        // 카드 1: 비자 여부 및 종류
        document.getElementById('infoVisa').innerHTML = `
            <p class="info-line"><strong>${escapeHtml(data.visaEntry.visaHeadline)}</strong></p>
            <p class="info-line">${escapeHtml(data.visaEntry.visaDetail)}</p>
        `;

        // 카드 2: 필수 입국 서류 및 체크
        document.getElementById('infoDocuments').innerHTML = `
            <p class="info-line"><strong>${escapeHtml(data.visaEntry.entryHeadline)}</strong></p>
            <p class="info-line">${escapeHtml(data.visaEntry.entryDetail)}</p>
        `;

        // 카드 3: 환율 및 통화 정보
        renderExchangeCard(data.exchangeRate, data.currencyCode);

        // 카드 4: 이용 가능 국제공항 및 비행시간
        renderAirportCard(data.airport);

        // 카드 5: 외교부 여행경보 단계
        document.getElementById('infoSafety').innerHTML = `
            <p class="info-line"><strong>${escapeHtml(data.travelAlert.alertHeadline)}</strong></p>
            <p class="info-line">${escapeHtml(data.travelAlert.embassyContact)}</p>
            <p class="info-line">${escapeHtml(data.travelAlert.consularCallCenter)}</p>
        `;

        // 카드 6: 현지 기본 정보
        document.getElementById('infoBasic').innerHTML = `
            <p class="info-line"><strong>공용어:</strong> ${escapeHtml(data.localBasic.language)}</p>
            <p class="info-line">시차: ${escapeHtml(data.localBasic.timeDiffDisplay)}</p>
            <p class="info-line">전압: ${escapeHtml(data.localBasic.voltage)}</p>
        `;
    }

    function renderExchangeCard(exchangeRate, fallbackCurrencyCode) {
        const container = document.getElementById('infoExchange');

        if (!exchangeRate) {
            const codeText = fallbackCurrencyCode ? `통화 코드: ${fallbackCurrencyCode}` : '통화 정보 확인 필요';
            container.innerHTML = `
                <p class="info-line"><strong>${escapeHtml(codeText)}</strong></p>
                <p class="info-line">환율 정보가 아직 동기화되지 않았습니다. 환율 동기화 후 최신 시세를 확인할 수 있습니다.</p>
            `;
            return;
        }

        const code = exchangeRate.currencyCode;
        const symbol = CURRENCY_SYMBOLS[code] || '';
        const titleSuffix = symbol ? `${code}, ${symbol}` : code;
        const baseUnit = Number(exchangeRate.baseUnit) || 1;
        const krwPerUnit = Number(exchangeRate.krwPerUnit) || 0;

        const formattedKrw = krwPerUnit.toLocaleString('ko-KR', { maximumFractionDigits: 1 });
        const updatedDate = exchangeRate.sourceUpdatedAt
            ? ` (기준일: ${String(exchangeRate.sourceUpdatedAt).slice(0, 10)})`
            : '';

        let sampleAmount;
        if (baseUnit >= 100) {
            sampleAmount = 1000;
        } else if (krwPerUnit < 500) {
            sampleAmount = 100;
        } else {
            sampleAmount = 10;
        }
        const sampleKrw = Math.round((krwPerUnit / baseUnit) * sampleAmount);

        container.innerHTML = `
            <p class="info-line"><strong>${escapeHtml(exchangeRate.currencyName)} (${escapeHtml(titleSuffix)})</strong></p>
            <p class="info-line">${baseUnit.toLocaleString('ko-KR')} ${escapeHtml(code)} = 약 ${formattedKrw}원${escapeHtml(updatedDate)}</p>
            <p class="info-line">[간이 계산기] ${sampleAmount.toLocaleString('ko-KR')} ${escapeHtml(code)} ≈ 약 ${sampleKrw.toLocaleString('ko-KR')}원 · 트래블로그, 트래블월렛 등 현지 카드 결제 활용 가능</p>
        `;
    }

    function renderAirportCard(airport) {
        const container = document.getElementById('infoAirport');
        const lines = [`<p class="info-line"><strong>${escapeHtml(airport.arrivalAirportDisplay)}</strong></p>`];

        const routes = Array.isArray(airport.routes) ? airport.routes : [];
        if (routes.length === 0) {
            lines.push('<p class="info-line">현재 등록된 출발 공항 직항 노선 정보가 없습니다.</p>');
        } else {
            for (let i = 0; i < routes.length; i += 2) {
                const pairText = routes
                    .slice(i, i + 2)
                    .map((item) => escapeHtml(item.displayText))
                    .join(' | ');
                lines.push(`<p class="info-line">${pairText}</p>`);
            }
        }

        container.innerHTML = lines.join('');
    }

    function renderTelecomSection(data) {
        const telecom = data.telecom;
        if (!telecom) return;

        document.getElementById('telecomEsimSummary').textContent = telecom.esimSummary;
        document.getElementById('telecomEsimDesc').textContent = telecom.internetRestricted
            ? '실물 유심 교체 없이 QR 스캔으로 즉시 사용 · 현지 인터넷 규제 우회(로밍망 경유) 지원 여부 확인 권장'
            : '실물 유심 교체 없이 QR 스캔으로 즉시 사용 · 한국 번호 문자 수신 유지 가능 · 간편하고 저렴';

        document.getElementById('telecomRoamingSummary').textContent = telecom.roamingSummary;
        document.getElementById('telecomRoamingDesc').textContent =
            '기존 번호 그대로 전화·문자 수신 가능 · 하루 3~5천원대 또는 기간별 로밍 패스';

        document.getElementById('telecomUsimSummary').textContent = telecom.usimSummary;
        document.getElementById('telecomUsimDesc').textContent = telecom.usimDesc;

        document.getElementById('telecomWifiSummary').textContent = telecom.wifiSummary;
        document.getElementById('telecomWifiDesc').textContent =
            '단말기 1대로 여러 명 동시 사용 · 매일 충전 및 휴대 필요 · 공항 대여 및 반납';

        document.getElementById('telecomTip').innerHTML =
            `💡 <strong>통신 팁:</strong> ${escapeHtml(telecom.tipText)}`;

        updateTelecomRecommendation(currentFilter);
    }

    function updateTelecomRecommendation(filterKey) {
        currentFilter = filterKey;
        const targetKey = TELECOM_FILTER_MAP[filterKey] || 'esim';

        filterTabs.forEach((tab) => {
            tab.classList.toggle('is-active', tab.dataset.filter === filterKey);
        });

        telecomOptions.forEach((card) => {
            card.classList.toggle('is-recommended', card.dataset.telecom === targetKey);
        });

        const pill = document.getElementById('telecomRecommendPill');
        if (!lastQueriedData || !lastQueriedData.telecom) {
            pill.textContent = '';
            return;
        }

        const days = lastQueriedData.stayDays;
        const formattedPrice = Number(lastQueriedData.telecom.esimEstimatedPrice).toLocaleString('ko-KR');

        if (targetKey === 'esim') {
            pill.textContent = `📱 ${days}일 일정 추천: eSIM (예상 약 ${formattedPrice}원~)`;
        } else if (targetKey === 'wifi') {
            pill.textContent = `📶 ${days}일 일정 추천: 포켓 와이파이 (3인 이상 유리)`;
        } else {
            pill.textContent = `📡 ${days}일 일정 추천: 통신사 로밍 (한국 번호 유지)`;
        }
    }

    // 체류 기간 직접 클릭 포커스 & 우측 위/아래 증감 버튼 (1~365일)
    const stayInputBox = stayDaysInput ? stayDaysInput.closest('.stay-input-box') : null;
    const stayDaysUpBtn = document.getElementById('stayDaysUpBtn');
    const stayDaysDownBtn = document.getElementById('stayDaysDownBtn');

    function stepStayDays(delta) {
        if (!stayDaysInput) return;
        const min = parseInt(stayDaysInput.min, 10) || 1;
        const max = parseInt(stayDaysInput.max, 10) || 365;
        const current = parseInt(stayDaysInput.value, 10) || 4;
        const next = Math.min(max, Math.max(min, current + delta));
        stayDaysInput.value = String(next);
    }

    if (stayInputBox && stayDaysInput) {
        stayInputBox.addEventListener('click', (e) => {
            if (!e.target.closest('.stay-stepper') && e.target !== stayDaysInput) {
                stayDaysInput.focus();
            }
        });
    }
    if (stayDaysUpBtn) {
        stayDaysUpBtn.addEventListener('click', () => stepStayDays(1));
    }
    if (stayDaysDownBtn) {
        stayDaysDownBtn.addEventListener('click', () => stepStayDays(-1));
    }

    // 이벤트 연결
    countrySelect.addEventListener('change', () => {
        loadCitiesByCountry(countrySelect.value);
    });

    searchForm.addEventListener('submit', (e) => {
        e.preventDefault();
        if (!isLoggedIn) {
            goToLogin();
            return;
        }
        fetchAndRenderTravelInfo();
    });

    filterTabs.forEach((tab) => {
        tab.addEventListener('click', () => {
            if (!isLoggedIn) {
                goToLogin();
                return;
            }
            updateTelecomRecommendation(tab.dataset.filter);
        });
    });

    telecomOptions.forEach((card) => {
        card.addEventListener('click', () => {
            if (!isLoggedIn) {
                goToLogin();
                return;
            }
            telecomOptions.forEach((c) => c.classList.remove('is-recommended'));
            card.classList.add('is-recommended');
        });
    });

    // 초기 진입 시 DB 국가 목록 로드
    loadCountries();
});
