/**
 * admin-travel-manage.js
 * 관리자 [서비스 및 지역의 정보 조회 및 수정] 페이지 스크립트
 * - API 수집 데이터: 조회 전용(읽기 전용) 표시 + 재동기화 버튼 제공
 * - 관리자 직접 관리 데이터: 수정·저장 지원
 */

document.addEventListener('DOMContentLoaded', () => {
    const csrfToken = document.querySelector('meta[name="_csrf"]')?.content || '';
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content || 'X-CSRF-TOKEN';

    const countrySelect = document.getElementById('manageCountrySelect');
    const citySelect = document.getElementById('manageCitySelect');

    const countryPanel = document.getElementById('countryManagePanel');
    const cityPanel = document.getElementById('cityManagePanel');

    const updateCountryForm = document.getElementById('updateCountryForm');
    const updateCountryBtn = document.getElementById('updateCountryBtn');
    const resyncCountryBtn = document.getElementById('resyncCountryBtn');
    const updateCountryMsg = document.getElementById('updateCountryMsg');

    const updateCityForm = document.getElementById('updateCityForm');
    const updateCityBtn = document.getElementById('updateCityBtn');
    const resyncRoutesBtn = document.getElementById('resyncRoutesBtn');
    const updateCityMsg = document.getElementById('updateCityMsg');
    const cityRoutesTableBody = document.getElementById('cityRoutesTableBody');

    function escapeHtml(val) {
        if (val === null || val === undefined) return '';
        return String(val)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    }

    function showMsg(el, text, isError = false) {
        if (!el) return;
        el.textContent = text;
        el.classList.toggle('is-error', isError);
        el.classList.toggle('is-success', !isError);
        el.hidden = false;
    }

    function parseNullableInt(raw) {
        if (raw === null || raw === undefined || String(raw).trim() === '') {
            return null;
        }
        const n = parseInt(raw, 10);
        return Number.isNaN(n) ? null : n;
    }

    function formatDateTime(raw) {
        if (!raw) return '미동기화';
        return String(raw).replace('T', ' ').slice(0, 16);
    }

    async function loadCountries(preferredCode) {
        try {
            const res = await fetch('/api/admin/travel/countries');
            if (!res.ok) throw new Error('국가 목록 로드 실패');
            const countries = await res.json();

            if (!Array.isArray(countries) || countries.length === 0) {
                countrySelect.innerHTML = '<option value="">등록된 국가 없음</option>';
                return;
            }

            countrySelect.innerHTML = '<option value="">조회할 국가를 선택하세요</option>';
            countries.forEach((c) => {
                const opt = document.createElement('option');
                opt.value = c.countryCode;
                opt.textContent = `${c.countryName} (${c.countryCode})`;
                countrySelect.appendChild(opt);
            });

            if (preferredCode) {
                countrySelect.value = preferredCode;
            }
        } catch (_) {
            countrySelect.innerHTML = '<option value="">국가 목록 로드 실패</option>';
        }
    }

    async function loadCountryDetailAndCities(countryCode, preferredCityId) {
        updateCountryMsg.hidden = true;
        updateCityMsg.hidden = true;

        if (!countryCode) {
            countryPanel.hidden = true;
            cityPanel.hidden = true;
            citySelect.innerHTML = '<option value="">국가를 먼저 선택하세요</option>';
            citySelect.disabled = true;
            return;
        }

        try {
            const [countryRes, citiesRes] = await Promise.all([
                fetch(`/api/admin/travel/countries/${encodeURIComponent(countryCode)}`),
                fetch(`/api/admin/travel/cities?countryCode=${encodeURIComponent(countryCode)}`)
            ]);

            if (!countryRes.ok) throw new Error('국가 상세 정보를 불러오지 못했습니다.');
            const countryDetail = await countryRes.json();
            renderCountryPanel(countryDetail);
            countryPanel.hidden = false;

            const cities = citiesRes.ok ? await citiesRes.json() : [];
            if (!Array.isArray(cities) || cities.length === 0) {
                citySelect.innerHTML = '<option value="">등록된 도시 없음</option>';
                citySelect.disabled = true;
                cityPanel.hidden = true;
            } else {
                citySelect.innerHTML = '<option value="">조회할 지역(도시)을 선택하세요</option>';
                cities.forEach((city) => {
                    const opt = document.createElement('option');
                    opt.value = city.cityId;
                    opt.textContent = `${city.cityName} (${city.mainAirportCode})`;
                    citySelect.appendChild(opt);
                });
                citySelect.disabled = false;

                const targetCityId = preferredCityId || String(cities[0].cityId);
                citySelect.value = targetCityId;
                await loadCityDetail(targetCityId);
            }
        } catch (err) {
            showMsg(updateCountryMsg, err.message || '국가 조회 실패', true);
        }
    }

    function renderCountryPanel(detail) {
        const api = detail.apiInfo || {};
        const manual = detail.manualInfo || {};

        document.getElementById('countryPanelTitle').textContent =
            `국가 정보 관리 - ${manual.countryName || ''} (${detail.countryCode})`;
        document.getElementById('apiCountryUpdatedText').textContent =
            `최근 갱신: ${formatDateTime(api.countryUpdatedAt)}`;

        // 읽기 전용 (API 데이터)
        document.getElementById('roVisaFreeDays').value =
            api.visaFreeDays !== null && api.visaFreeDays !== undefined
                ? (api.visaFreeDays > 0 ? `최대 ${api.visaFreeDays}일 무비자` : '0일 (비자 필요)')
                : '미수집';
        document.getElementById('roVisaSummary').value = api.visaSummary || '미수집';
        document.getElementById('roAlertLevel').value = api.travelAlertLevel || '미수집';
        document.getElementById('roAlertRemark').value = api.travelAlertRemark || '미수집';

        if (api.exchangeKrwPerUnit !== null && api.exchangeKrwPerUnit !== undefined) {
            const unit = api.exchangeBaseUnit || 1;
            const code = manual.currencyCode || '';
            document.getElementById('roExchangeRate').value =
                `${unit} ${code} = ${Number(api.exchangeKrwPerUnit).toLocaleString('ko-KR')}원 (${api.exchangeCurrencyName || code})`;
            document.getElementById('roExchangeTime').value = formatDateTime(api.exchangeSourceUpdatedAt);
        } else {
            document.getElementById('roExchangeRate').value = '환율 미동기화';
            document.getElementById('roExchangeTime').value = '미동기화';
        }

        // 수정 가능 (직접 관리 데이터)
        document.getElementById('editCountryCode').value = detail.countryCode || '';
        document.getElementById('editCountryName').value = manual.countryName || '';
        document.getElementById('editCountryEngName').value = manual.countryEngName || '';
        document.getElementById('editCurrencyCode').value = manual.currencyCode || '';
        document.getElementById('editCurrencyName').value = manual.currencyName || '';
        document.getElementById('editCurrencyBaseUnit').value = String(manual.currencyBaseUnit || 1);
        document.getElementById('editLanguage').value = manual.language || '';
        document.getElementById('editTimeDiffHours').value =
            manual.timeDiffHours !== null && manual.timeDiffHours !== undefined ? manual.timeDiffHours : '';
        document.getElementById('editVoltage').value = manual.voltage || '';
        document.getElementById('editEmbassyContact').value = manual.embassyContact || '';
        document.getElementById('editPassportMonths').value = manual.passportValidityMonths || 6;
        document.getElementById('editEntryRequirements').value = manual.entryRequirements || '';

        document.getElementById('editEsimDailyPrice').value =
            manual.esimDailyPrice !== null && manual.esimDailyPrice !== undefined ? manual.esimDailyPrice : '';
        document.getElementById('editInternetRestricted').checked = Boolean(manual.internetRestricted);
        document.getElementById('editTelecomTip').value = manual.telecomTip || '';
        document.getElementById('editRoamingSummary').value = manual.roamingSummary || '';
        document.getElementById('editUsimSummary').value = manual.usimSummary || '';
        document.getElementById('editWifiSummary').value = manual.wifiSummary || '';
    }

    async function loadCityDetail(cityId) {
        updateCityMsg.hidden = true;
        if (!cityId) {
            cityPanel.hidden = true;
            return;
        }

        try {
            const res = await fetch(`/api/admin/travel/cities/${encodeURIComponent(cityId)}`);
            if (!res.ok) throw new Error('지역(도시) 상세 정보를 불러오지 못했습니다.');
            const detail = await res.json();
            renderCityPanel(detail);
            cityPanel.hidden = false;
        } catch (err) {
            showMsg(updateCityMsg, err.message || '도시 조회 실패', true);
        }
    }

    function renderCityPanel(detail) {
        const manual = detail.manualInfo || {};
        document.getElementById('cityPanelTitle').textContent =
            `지역(도시) 및 공항 노선 관리 - ${manual.cityName || ''} (${manual.mainAirportCode || ''})`;

        document.getElementById('editCityName').value = manual.cityName || '';
        document.getElementById('editCityTags').value = manual.cityTags || '';
        document.getElementById('editMainAirportCode').value = manual.mainAirportCode || '';
        document.getElementById('editMainAirportName').value = manual.mainAirportName || '';
        document.getElementById('editConsulateContact').value = manual.consulateContact || '';

        const routes = Array.isArray(detail.routes) ? detail.routes : [];
        cityRoutesTableBody.innerHTML = routes.map((r) => {
            const statusHtml = r.operating
                ? '<span class="adm-status-ok">운항 확인됨 (true)</span>'
                : '<span class="adm-status-wait">미확인 (false)</span>';
            const confirmedText = r.lastConfirmedAt ? formatDateTime(r.lastConfirmedAt) : '-';
            const minsVal = r.avgFlightMinutes !== null && r.avgFlightMinutes !== undefined ? r.avgFlightMinutes : '';

            return `
                <tr>
                    <td class="is-readonly">${escapeHtml(r.depAirportName)} (${escapeHtml(r.depAirportCode)})</td>
                    <td class="is-readonly">${escapeHtml(r.arrAirportCode)}</td>
                    <td class="is-readonly">${statusHtml}</td>
                    <td class="is-readonly">${escapeHtml(confirmedText)}</td>
                    <td>
                        <input type="number" class="adm-input edit-route-min"
                               data-dep="${escapeHtml(r.depAirportCode)}"
                               value="${escapeHtml(minsVal)}"
                               min="1" placeholder="분 입력 (예: 110)">
                    </td>
                </tr>
            `;
        }).join('');
    }

    // 이벤트: 국가 선택 변경
    countrySelect.addEventListener('change', () => {
        loadCountryDetailAndCities(countrySelect.value);
    });

    // 이벤트: 도시 선택 변경
    citySelect.addEventListener('change', () => {
        loadCityDetail(citySelect.value);
    });

    // 이벤트: 국가 직접 관리 정보 수정 저장
    updateCountryForm.addEventListener('submit', async (e) => {
        e.preventDefault();
        const code = countrySelect.value;
        if (!code) return;

        updateCountryBtn.disabled = true;
        updateCountryMsg.hidden = true;

        const payload = {
            countryName: document.getElementById('editCountryName').value.trim(),
            countryEngName: document.getElementById('editCountryEngName').value.trim(),
            currencyCode: document.getElementById('editCurrencyCode').value.trim().toUpperCase(),
            currencyName: document.getElementById('editCurrencyName').value.trim(),
            currencyBaseUnit: parseNullableInt(document.getElementById('editCurrencyBaseUnit').value) || 1,
            language: document.getElementById('editLanguage').value.trim(),
            timeDiffHours: parseNullableInt(document.getElementById('editTimeDiffHours').value),
            voltage: document.getElementById('editVoltage').value.trim(),
            embassyContact: document.getElementById('editEmbassyContact').value.trim(),
            passportValidityMonths: parseNullableInt(document.getElementById('editPassportMonths').value) || 6,
            entryRequirements: document.getElementById('editEntryRequirements').value.trim(),
            esimDailyPrice: parseNullableInt(document.getElementById('editEsimDailyPrice').value),
            internetRestricted: document.getElementById('editInternetRestricted').checked,
            telecomTip: document.getElementById('editTelecomTip').value.trim(),
            roamingSummary: document.getElementById('editRoamingSummary').value.trim(),
            usimSummary: document.getElementById('editUsimSummary').value.trim(),
            wifiSummary: document.getElementById('editWifiSummary').value.trim()
        };

        try {
            const headers = { 'Content-Type': 'application/json' };
            if (csrfToken) headers[csrfHeader] = csrfToken;

            const res = await fetch(`/api/admin/travel/countries/${encodeURIComponent(code)}`, {
                method: 'PUT',
                headers,
                body: JSON.stringify(payload)
            });
            const data = await res.json();
            if (!res.ok) throw new Error(data.message || '국가 정보 수정에 실패했습니다.');

            renderCountryPanel(data.country);
            await loadCountries(code);
            showMsg(updateCountryMsg, data.message, false);
        } catch (err) {
            showMsg(updateCountryMsg, err.message || '국가 정보 수정 중 오류 발생', true);
        } finally {
            updateCountryBtn.disabled = false;
        }
    });

    // 이벤트: 국가 외부 API 재동기화
    resyncCountryBtn.addEventListener('click', async () => {
        const code = countrySelect.value;
        if (!code) return;

        resyncCountryBtn.disabled = true;
        updateCountryMsg.hidden = true;

        try {
            const headers = {};
            if (csrfToken) headers[csrfHeader] = csrfToken;

            const currencyName = document.getElementById('editCurrencyName').value.trim();
            const baseUnit = document.getElementById('editCurrencyBaseUnit').value;
            const params = new URLSearchParams();
            if (currencyName) params.set('currencyName', currencyName);
            if (baseUnit) params.set('baseUnit', baseUnit);

            const res = await fetch(`/api/admin/travel/countries/${encodeURIComponent(code)}/sync?${params.toString()}`, {
                method: 'POST',
                headers
            });
            const data = await res.json();
            if (!res.ok) throw new Error(data.message || 'API 재동기화 실패');

            renderCountryPanel(data.country);
            const sync = data.syncResult || {};
            showMsg(
                updateCountryMsg,
                `${data.message} [비자: ${sync.visaSynced ? '성공' : '실패'}, 여행경보: ${sync.alarmSynced ? '성공' : '실패'}, 환율: ${sync.exchangeSynced ? '성공' : '실패'}]`,
                false
            );
        } catch (err) {
            showMsg(updateCountryMsg, err.message || 'API 재동기화 중 오류 발생', true);
        } finally {
            resyncCountryBtn.disabled = false;
        }
    });

    // 이벤트: 도시 및 비행시간 수정 저장
    updateCityForm.addEventListener('submit', async (e) => {
        e.preventDefault();
        const cityId = citySelect.value;
        if (!cityId) return;

        updateCityBtn.disabled = true;
        updateCityMsg.hidden = true;

        const routeFlightTimes = [];
        document.querySelectorAll('.edit-route-min').forEach((input) => {
            routeFlightTimes.push({
                depAirportCode: input.dataset.dep,
                avgFlightMinutes: parseNullableInt(input.value)
            });
        });

        const payload = {
            cityName: document.getElementById('editCityName').value.trim(),
            cityTags: document.getElementById('editCityTags').value.trim(),
            mainAirportCode: document.getElementById('editMainAirportCode').value.trim().toUpperCase(),
            mainAirportName: document.getElementById('editMainAirportName').value.trim(),
            consulateContact: document.getElementById('editConsulateContact').value.trim(),
            routeFlightTimes
        };

        try {
            const headers = { 'Content-Type': 'application/json' };
            if (csrfToken) headers[csrfHeader] = csrfToken;

            const res = await fetch(`/api/admin/travel/cities/${encodeURIComponent(cityId)}`, {
                method: 'PUT',
                headers,
                body: JSON.stringify(payload)
            });
            const data = await res.json();
            if (!res.ok) throw new Error(data.message || '도시 수정에 실패했습니다.');

            renderCityPanel(data.city);
            showMsg(updateCityMsg, data.message, false);
        } catch (err) {
            showMsg(updateCityMsg, err.message || '도시 수정 중 오류 발생', true);
        } finally {
            updateCityBtn.disabled = false;
        }
    });

    // 이벤트: 공항 노선 API 재동기화
    resyncRoutesBtn.addEventListener('click', async () => {
        const cityId = citySelect.value;
        if (!cityId) return;

        resyncRoutesBtn.disabled = true;
        updateCityMsg.hidden = true;

        try {
            const headers = {};
            if (csrfToken) headers[csrfHeader] = csrfToken;

            const res = await fetch(`/api/admin/travel/cities/${encodeURIComponent(cityId)}/sync-routes`, {
                method: 'POST',
                headers
            });
            const data = await res.json();
            if (!res.ok) throw new Error(data.message || '공항 노선 동기화 실패');

            renderCityPanel(data.city);
            showMsg(updateCityMsg, data.message, false);
        } catch (err) {
            showMsg(updateCityMsg, err.message || '공항 노선 동기화 중 오류 발생', true);
        } finally {
            resyncRoutesBtn.disabled = false;
        }
    });

    loadCountries();
});
