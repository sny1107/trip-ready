/**
 * admin-travel-add.js
 * 관리자 [서비스 국가 및 지역 추가] 페이지 스크립트
 */

document.addEventListener('DOMContentLoaded', () => {
    const csrfToken = document.querySelector('meta[name="_csrf"]')?.content || '';
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content || 'X-CSRF-TOKEN';

    const createCountryForm = document.getElementById('createCountryForm');
    const createCountryBtn = document.getElementById('createCountryBtn');
    const createCountryMsg = document.getElementById('createCountryMsg');

    const createCityForm = document.getElementById('createCityForm');
    const createCityBtn = document.getElementById('createCityBtn');
    const createCityMsg = document.getElementById('createCityMsg');
    const cityCountrySelect = document.getElementById('addCityCountrySelect');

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

    async function loadCountries(preferredCode) {
        try {
            const res = await fetch('/api/admin/travel/countries');
            if (!res.ok) throw new Error('국가 목록을 불러오지 못했습니다.');
            const countries = await res.json();

            if (!Array.isArray(countries) || countries.length === 0) {
                cityCountrySelect.innerHTML = '<option value="">등록된 국가 없음 (위에서 먼저 국가를 추가하세요)</option>';
                return;
            }

            cityCountrySelect.innerHTML = '<option value="">소속 국가를 선택하세요</option>';
            countries.forEach((c) => {
                const opt = document.createElement('option');
                opt.value = c.countryCode;
                opt.textContent = `${c.countryName} (${c.countryCode})`;
                cityCountrySelect.appendChild(opt);
            });

            if (preferredCode) {
                cityCountrySelect.value = preferredCode;
            }
        } catch (err) {
            cityCountrySelect.innerHTML = '<option value="">국가 목록 로드 실패</option>';
        }
    }

    // 1. 신규 서비스 국가 등록
    createCountryForm.addEventListener('submit', async (e) => {
        e.preventDefault();
        createCountryBtn.disabled = true;
        createCountryMsg.hidden = true;

        const payload = {
            countryCode: document.getElementById('addCountryCode').value.trim().toUpperCase(),
            countryName: document.getElementById('addCountryName').value.trim(),
            countryEngName: document.getElementById('addCountryEngName').value.trim(),
            currencyCode: document.getElementById('addCurrencyCode').value.trim().toUpperCase(),
            currencyName: document.getElementById('addCurrencyName').value.trim(),
            currencyBaseUnit: parseNullableInt(document.getElementById('addCurrencyBaseUnit').value) || 1,
            language: document.getElementById('addLanguage').value.trim(),
            timeDiffHours: parseNullableInt(document.getElementById('addTimeDiffHours').value),
            voltage: document.getElementById('addVoltage').value.trim(),
            embassyContact: document.getElementById('addEmbassyContact').value.trim(),
            passportValidityMonths: parseNullableInt(document.getElementById('addPassportMonths').value) || 6,
            entryRequirements: document.getElementById('addEntryRequirements').value.trim(),
            esimDailyPrice: parseNullableInt(document.getElementById('addEsimDailyPrice').value),
            internetRestricted: document.getElementById('addInternetRestricted').checked,
            telecomTip: document.getElementById('addTelecomTip').value.trim(),
            roamingSummary: document.getElementById('addRoamingSummary').value.trim(),
            usimSummary: document.getElementById('addUsimSummary').value.trim(),
            wifiSummary: document.getElementById('addWifiSummary').value.trim()
        };

        try {
            const headers = { 'Content-Type': 'application/json' };
            if (csrfToken) headers[csrfHeader] = csrfToken;

            const res = await fetch('/api/admin/travel/countries', {
                method: 'POST',
                headers,
                body: JSON.stringify(payload)
            });
            const data = await res.json();
            if (!res.ok) {
                throw new Error(data.message || '국가 등록에 실패했습니다.');
            }

            const sync = data.syncResult || {};
            const syncSummary = `[API 동기화 결과 - 비자: ${sync.visaSynced ? '성공' : '미반영'}, 여행경보: ${sync.alarmSynced ? '성공' : '미반영'}, 환율: ${sync.exchangeSynced ? '성공' : '미반영'}]`;
            showMsg(createCountryMsg, `${data.message} ${syncSummary}`, false);

            const addedCode = payload.countryCode;
            createCountryForm.reset();
            document.getElementById('addPassportMonths').value = '6';
            await loadCountries(addedCode);
        } catch (err) {
            showMsg(createCountryMsg, err.message || '국가 등록 중 오류가 발생했습니다.', true);
        } finally {
            createCountryBtn.disabled = false;
        }
    });

    // 2. 신규 서비스 지역(도시) 등록
    createCityForm.addEventListener('submit', async (e) => {
        e.preventDefault();
        createCityBtn.disabled = true;
        createCityMsg.hidden = true;

        const routeFlightTimes = [];
        document.querySelectorAll('.add-route-min').forEach((input) => {
            const mins = parseNullableInt(input.value);
            if (mins !== null && mins > 0) {
                routeFlightTimes.push({
                    depAirportCode: input.dataset.dep,
                    avgFlightMinutes: mins
                });
            }
        });

        const payload = {
            countryCode: cityCountrySelect.value,
            cityName: document.getElementById('addCityName').value.trim(),
            mainAirportCode: document.getElementById('addMainAirportCode').value.trim().toUpperCase(),
            mainAirportName: document.getElementById('addMainAirportName').value.trim(),
            consulateContact: document.getElementById('addConsulateContact').value.trim(),
            cityTags: document.getElementById('addCityTags').value.trim(),
            routeFlightTimes
        };

        try {
            const headers = { 'Content-Type': 'application/json' };
            if (csrfToken) headers[csrfHeader] = csrfToken;

            const res = await fetch('/api/admin/travel/cities', {
                method: 'POST',
                headers,
                body: JSON.stringify(payload)
            });
            const data = await res.json();
            if (!res.ok) {
                throw new Error(data.message || '지역(도시) 등록에 실패했습니다.');
            }

            const selectedCountry = cityCountrySelect.value;
            const syncNote = data.airportSynced ? '(공항 취항 노선 API 동기화 완료)' : '(도시 저장 완료 · 공항 API는 조회/수정 메뉴에서 재동기화 가능)';
            showMsg(createCityMsg, `${data.message} ${syncNote}`, false);

            createCityForm.reset();
            cityCountrySelect.value = selectedCountry;
        } catch (err) {
            showMsg(createCityMsg, err.message || '지역(도시) 등록 중 오류가 발생했습니다.', true);
        } finally {
            createCityBtn.disabled = false;
        }
    });

    loadCountries();
});
