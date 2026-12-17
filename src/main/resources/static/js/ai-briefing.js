/**
 * ai-briefing.js
 * AI 유의사항 브리핑 + 유사 조건 대체 여행지 추천 렌더링
 * travel-core.js의 조회가 끝나면 window.loadBriefing(cityId, stayDays, cityName)이 호출됨
 */
(() => {
    // main.css의 class 이름에 맞춤
    const CLASS = {
        tag: 'briefing-tag',
        item: 'briefing-item',
        alternative: 'alternative-btn',
        separator: 'alternative-sep'
    };
    const TITLE_SUFFIX = '여행 시 꼭 확인해야 할 유의사항 (AI 브리핑 · 외교부 안전 정보 기반)';

    let requestSeq = 0; // 마지막 요청 번호 (빠르게 여러 번 조회할 때 이전 응답 무시용)

    // 요소 만들기 도우미 (textContent 사용 → XSS 방지)
    function el(tag, className, text) {
        const node = document.createElement(tag);
        if (className) node.className = className;
        if (text !== undefined && text !== null) node.textContent = text;
        return node;
    }

    async function loadBriefing(cityId, stayDays, cityName) {
        const seq = ++requestSeq;

        const titleEl = document.getElementById('briefingTitle');
        const tagsEl = document.getElementById('briefingTags');
        const listEl = document.getElementById('briefingList');
        const metaEl = document.getElementById('briefingMeta');
        const altEl = document.getElementById('alternativeList');

        // 1) 로딩 상태 표시
        titleEl.textContent = `💡 ${cityName ? cityName + ' ' : ''}${TITLE_SUFFIX}`;
        tagsEl.replaceChildren();
        listEl.replaceChildren(el('li', CLASS.item, '🤖 AI가 유의사항을 정리하고 있어요... (최초 조회 시 몇 초 걸릴 수 있어요)'));
        metaEl.textContent = '';
        altEl.replaceChildren(el('span', null, '추천 여행지를 찾는 중...'));

        try {
            // 2) API 호출
            const params = new URLSearchParams({ cityId: String(cityId), days: String(stayDays) });
            const response = await fetch(`/api/briefing?${params.toString()}`);
            if (!response.ok) throw new Error(`HTTP ${response.status}`);
            const data = await response.json();

            if (seq !== requestSeq) return; // 더 최근 요청이 있으면 이 응답은 버림
            render(data, { tagsEl, listEl, metaEl, altEl });
        } catch (error) {
            if (seq !== requestSeq) return;
            console.warn('AI 브리핑 조회 실패:', error);
            listEl.replaceChildren(el('li', CLASS.item, '⚠️ AI 브리핑을 불러오지 못했습니다. 잠시 후 다시 조회해 주세요.'));
            altEl.replaceChildren();
        }
    }

    function render(data, { tagsEl, listEl, metaEl, altEl }) {
        // 태그
        const tags = Array.isArray(data.tags) ? data.tags : [];
        tagsEl.replaceChildren(...tags.map((tag) => el('span', CLASS.tag, tag)));

        // 유의사항 목록 (main.css에서 list-style: none이라 번호를 직접 붙임)
        const precautions = Array.isArray(data.precautions) ? data.precautions : [];
        listEl.replaceChildren(...precautions.map((p, i) => {
            const li = el('li', CLASS.item);
            li.append(
                document.createTextNode(`${i + 1}. ${p.icon ?? ''} `),
                el('strong', null, `${p.title}:`),
                document.createTextNode(` ${p.desc}`)
            );
            return li;
        }));

        // 하단 출처 문구
        metaEl.textContent = data.aiGenerated
            ? 'AI가 외교부 여행경보 데이터를 바탕으로 생성한 정보로, 실제와 다를 수 있습니다 | 출처: 외교부 해외안전여행'
            : 'AI 브리핑을 생성하지 못해 기본 안내를 표시합니다.';

        // 대체 여행지 (도시 사이에 | 구분선 넣기)
        const alternatives = Array.isArray(data.alternatives) ? data.alternatives : [];
        if (alternatives.length === 0) {
            altEl.replaceChildren(el('span', null, '추천할 대체 여행지가 없습니다.'));
            return;
        }

        const nodes = [];
        alternatives.forEach((alt, i) => {
            if (i > 0) nodes.push(el('span', CLASS.separator, '|'));

            const btn = el('button', CLASS.alternative, `${alt.countryName} ${alt.cityName}`);
            btn.type = 'button';
            btn.addEventListener('click', () => goToCity(alt.countryCode, alt.cityId));
            nodes.push(btn);
        });
        altEl.replaceChildren(...nodes);
    }

    // 대체 여행지 클릭 → 검색 바 값을 바꾸고 다시 조회
    async function goToCity(countryCode, cityId) {
        const countrySelect = document.getElementById('countrySelect');
        const citySelect = document.getElementById('citySelect');
        const searchForm = document.getElementById('travelSearchForm');

        countrySelect.value = countryCode;
        countrySelect.dispatchEvent(new Event('change')); // travel-core.js가 도시 목록을 다시 불러옴

        const loaded = await waitFor(() =>
            [...citySelect.options].some((o) => o.value === String(cityId)));
        if (!loaded) return;

        citySelect.value = String(cityId);
        searchForm.requestSubmit(); // travel-core.js의 조회 로직 실행
        window.scrollTo({ top: 0, behavior: 'smooth' });
    }

    // 조건이 참이 될 때까지 0.1초마다 확인 (최대 3초)
    function waitFor(condition, timeoutMs = 3000) {
        return new Promise((resolve) => {
            const start = Date.now();
            (function check() {
                if (condition()) return resolve(true);
                if (Date.now() - start > timeoutMs) return resolve(false);
                setTimeout(check, 100);
            })();
        });
    }

    window.loadBriefing = loadBriefing; // travel-core.js에서 부를 수 있게 공개
})();