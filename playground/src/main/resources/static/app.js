const state = {
  catalog: [],
  selectedPgId: null,
  selectedApiId: null,
  selectedPresetId: null,
  targetMode: 'MOCK',
  simulateOutcome: 'SUCCESS',
  showSecrets: false,
  activeInspectorTab: 'response',
  authPerPg: {},
  envPerPg: {},
  subdomainPerPg: {},
  customBaseUrlPerPg: {},
  lastResult: null,
  history: []
};

const els = {
  catalogStatsLabel: document.getElementById('catalog-stats-label'),
  modeMockBtn: document.getElementById('mode-mock-btn'),
  modeLiveBtn: document.getElementById('mode-live-btn'),
  pgTabs: document.getElementById('pg-provider-tabs'),
  pgVersionChip: document.getElementById('pg-version-chip'),
  pgSummaryText: document.getElementById('pg-summary-text'),
  pgPortalDocLink: document.getElementById('pg-portal-doc-link'),
  apiFilterInput: document.getElementById('api-filter-input'),
  apiListContainer: document.getElementById('api-list-container'),
  selectedMethodBadge: document.getElementById('selected-method-badge'),
  selectedEndpointPath: document.getElementById('selected-endpoint-path'),
  selectedApiTitle: document.getElementById('selected-api-title'),
  selectedApiDesc: document.getElementById('selected-api-desc'),
  selectedJavaSignature: document.getElementById('selected-java-signature'),
  selectedDocLinks: document.getElementById('selected-doc-links'),
  toggleSecretBtn: document.getElementById('toggle-secret-visibility-btn'),
  authFieldsContainer: document.getElementById('auth-fields-container'),
  paramFieldsContainer: document.getElementById('param-fields-container'),
  presetBar: document.getElementById('preset-bar'),
  requestDtoBadge: document.getElementById('request-dto-badge'),
  jsonValidityBadge: document.getElementById('json-validity-badge'),
  formatJsonBtn: document.getElementById('format-json-btn'),
  resetJsonBtn: document.getElementById('reset-json-btn'),
  copyRequestJsonBtn: document.getElementById('copy-request-json-btn'),
  editorBodyWrap: document.getElementById('editor-body-wrap'),
  editorLineNumbers: document.getElementById('editor-line-numbers'),
  requestJsonEditor: document.getElementById('request-json-editor'),
  bodylessNotice: document.getElementById('bodyless-notice'),
  sendRequestBtn: document.getElementById('send-request-btn'),
  sendRequestBtnLabel: document.getElementById('send-request-btn-label'),
  responseStatusPill: document.getElementById('response-status-pill'),
  responseJavaTypeChip: document.getElementById('response-java-type-chip'),
  responseLatencyChip: document.getElementById('response-latency-chip'),
  copyResponseBtn: document.getElementById('copy-response-btn'),
  responseJsonViewer: document.getElementById('response-json-viewer'),
  sdkLogsViewer: document.getElementById('sdk-logs-viewer'),
  wirePayloadViewer: document.getElementById('wire-payload-viewer'),
  historyListContainer: document.getElementById('history-list-container'),
  historyCountBadge: document.getElementById('history-count-badge'),
  dtoToStringValue: document.getElementById('dto-tostring-value')
};

function currentPg() {
  return state.catalog.find((p) => p.id === state.selectedPgId) || null;
}

function currentApi() {
  const pg = currentPg();
  if (!pg) return null;
  return pg.apis.find((a) => a.id === state.selectedApiId) || null;
}

function computeDisplayTargetUrl(pg) {
  const env = state.envPerPg[pg.id];
  if (env === 'CUSTOM') {
    return state.customBaseUrlPerPg[pg.id] || '';
  }
  if (!pg.separateEnvironmentUrls) {
    return pg.defaultLiveBaseUrl;
  }
  if (pg.id === 'checkoutcom') {
    const prefix = (state.subdomainPerPg[pg.id] || '').trim().toLowerCase();
    if (prefix) {
      return env === 'LIVE'
        ? `https://${prefix}.api.checkout.com`
        : `https://${prefix}.api.sandbox.checkout.com`;
    }
  }
  return env === 'LIVE' ? pg.defaultLiveBaseUrl : pg.defaultSandboxBaseUrl;
}

function adaptWorldpayHateoasSampleOrigin(pg, rawValue) {
  if (pg.id !== 'worldpayaccess' || state.targetMode !== 'LIVE' || !rawValue) {
    return rawValue;
  }
  const env = state.envPerPg[pg.id];
  if (env === 'LIVE' && rawValue.startsWith('https://try.access.worldpay.com/')) {
    return 'https://access.worldpay.com' + rawValue.substring('https://try.access.worldpay.com'.length);
  }
  if (env === 'SANDBOX' && rawValue.startsWith('https://access.worldpay.com/')) {
    return 'https://try.access.worldpay.com' + rawValue.substring('https://access.worldpay.com'.length);
  }
  return rawValue;
}

function syncExistingWorldpayHateoasInputs(pg) {
  if (pg.id !== 'worldpayaccess' || state.targetMode !== 'LIVE') return;
  document.querySelectorAll('.path-param-input').forEach((input) => {
    input.value = adaptWorldpayHateoasSampleOrigin(pg, input.value);
  });
}

function generateUuid() {
  if (window.crypto && window.crypto.randomUUID) {
    return window.crypto.randomUUID();
  }
  return 'idem-' + Date.now() + '-' + Math.random().toString(16).slice(2, 10);
}

function escapeHtml(raw) {
  return String(raw ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;');
}

function highlightJson(jsonText) {
  const escaped = escapeHtml(jsonText);
  const tokenRegex = /("(\\u[a-zA-Z0-9]{4}|\\[^u]|[^\\"])*"(\s*:)?|\b(true|false|null)\b|-?\d+(?:\.\d*)?(?:[eE][+\-]?\d+)?)/g;
  return escaped.replace(tokenRegex, (match) => {
    if (/^"/.test(match)) {
      if (/:$/.test(match)) {
        return `<span class="tok-key">${match}</span>`;
      }
      if (match.includes('[MASKED]')) {
        return `<span class="tok-masked">${match}</span>`;
      }
      return `<span class="tok-str">${match}</span>`;
    }
    if (/true|false/.test(match)) {
      return `<span class="tok-bool">${match}</span>`;
    }
    if (/null/.test(match)) {
      return `<span class="tok-null">${match}</span>`;
    }
    return `<span class="tok-num">${match}</span>`;
  });
}

function highlightLogMasks(logText) {
  return escapeHtml(logText).replace(
    /(\[MASKED\]|(?:sk|rk|pi|seti|skey|tokn)_\[MASKED\])/g,
    '<span class="tok-masked">$1</span>'
  );
}

async function initCatalog() {
  const res = await fetch('/api/playground/catalog');
  state.catalog = await res.json();

  let totalClients = new Set();
  let totalApis = 0;
  state.catalog.forEach((pg) => {
    state.authPerPg[pg.id] = {
      username: pg.defaultMockUsername || '',
      password: pg.defaultMockPassword || '',
      bearerToken: pg.defaultMockBearerToken || '',
      extraHeaderValue: ''
    };
    state.envPerPg[pg.id] = pg.separateEnvironmentUrls ? 'SANDBOX' : 'SINGLE';
    state.subdomainPerPg[pg.id] = '';
    state.customBaseUrlPerPg[pg.id] = pg.defaultSandboxBaseUrl || pg.defaultLiveBaseUrl || '';
    pg.apis.forEach((api) => {
      totalClients.add(api.clientName);
      totalApis += 1;
    });
  });

  els.catalogStatsLabel.textContent =
    `Java 17 · Spring RestClient SDK · ${state.catalog.length} PGs · ${totalClients.size} Clients · ${totalApis} APIs`;

  if (state.catalog.length > 0) {
    selectPg(state.catalog[0].id);
  }
}

function selectPg(pgId) {
  state.selectedPgId = pgId;
  els.apiFilterInput.value = '';
  renderPgTabs();
  renderPgSummary();
  renderApiSidebar();

  const pg = currentPg();
  if (pg && pg.apis.length > 0) {
    selectApi(pg.apis[0].id);
  }
}

function selectApi(apiId) {
  state.selectedApiId = apiId;
  renderApiSidebar();

  const api = currentApi();
  if (!api) return;

  state.selectedPresetId = api.presets && api.presets.length > 0 ? api.presets[0].id : null;
  renderApiSpec(api);
  renderAuthAndParams(currentPg(), api);
  renderPresetsAndEditor(api);
}

function renderPgTabs() {
  els.pgTabs.innerHTML = '';
  state.catalog.forEach((pg) => {
    const btn = document.createElement('button');
    btn.type = 'button';
    btn.id = `pg-tab-${pg.id}`;
    btn.className = `pg-tab-btn${pg.id === state.selectedPgId ? ' active' : ''}`;
    const envBadge = pg.separateEnvironmentUrls
      ? '<span class="pg-env-badge" title="Live / Sandbox 엔드포인트 URL 분리">Live/Sandbox URL 분리</span>'
      : '';
    btn.innerHTML = `
      <span class="pg-tab-name">${escapeHtml(pg.name)}</span>
      <span class="pg-tab-proto">${escapeHtml(pg.protocolBadge)}</span>
      ${envBadge}
      <span class="pg-tab-count">${pg.apis.length} APIs</span>
    `;
    btn.addEventListener('click', () => selectPg(pg.id));
    els.pgTabs.appendChild(btn);
  });
}

function renderPgSummary() {
  const pg = currentPg();
  if (!pg) return;
  els.pgVersionChip.textContent = pg.versionHeader;
  const endpointNote = pg.separateEnvironmentUrls
    ? ` [Live: ${pg.defaultLiveBaseUrl} | Sandbox: ${pg.defaultSandboxBaseUrl}]`
    : ` [단일 URL: ${pg.defaultLiveBaseUrl} · 인증키로 환경 구분]`;
  els.pgSummaryText.textContent = `${pg.koName} — ${pg.summary}${endpointNote}`;
  els.pgPortalDocLink.href = pg.officialDocsUrl;
  els.pgPortalDocLink.textContent = `${pg.name} 공식 API 레퍼런스 ↗`;
}

function renderApiSidebar() {
  const pg = currentPg();
  if (!pg) return;
  const keyword = (els.apiFilterInput.value || '').trim().toLowerCase();

  const grouped = new Map();
  pg.apis.forEach((api) => {
    if (keyword) {
      const hay = `${api.title} ${api.methodName} ${api.httpMethod} ${api.endpointPath} ${api.clientName}`.toLowerCase();
      if (!hay.includes(keyword)) return;
    }
    if (!grouped.has(api.clientName)) {
      grouped.set(api.clientName, []);
    }
    grouped.get(api.clientName).push(api);
  });

  els.apiListContainer.innerHTML = '';
  grouped.forEach((apis, clientName) => {
    const groupEl = document.createElement('div');
    groupEl.className = 'client-group';
    const titleEl = document.createElement('div');
    titleEl.className = 'client-group-title';
    titleEl.textContent = clientName;
    groupEl.appendChild(titleEl);

    apis.forEach((api) => {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.id = `api-item-${api.id.replace('.', '-')}`;
      btn.className = `api-item-btn${api.id === state.selectedApiId ? ' active' : ''}`;
      btn.innerHTML = `
        <div class="api-item-top">
          <span class="method-badge method-${escapeHtml(api.httpMethod)}">${escapeHtml(api.httpMethod)}</span>
          <span class="api-item-title">${escapeHtml(api.title)}</span>
        </div>
        <div class="api-item-path">${escapeHtml(api.methodName)} · ${escapeHtml(api.endpointPath)}</div>
      `;
      btn.addEventListener('click', () => selectApi(api.id));
      groupEl.appendChild(btn);
    });

    els.apiListContainer.appendChild(groupEl);
  });
}

function renderApiSpec(api) {
  els.selectedMethodBadge.className = `method-badge method-${api.httpMethod}`;
  els.selectedMethodBadge.textContent = api.httpMethod;
  els.selectedEndpointPath.textContent = api.endpointPath;
  els.selectedApiTitle.textContent = api.title;
  els.selectedApiDesc.textContent = api.description;
  els.selectedJavaSignature.textContent = `SDK Method: ${api.javaSignature}`;

  els.selectedDocLinks.innerHTML = '<span class="doc-links-label">공식 API 문서:</span>';
  (api.docLinks || []).forEach((doc, idx) => {
    const a = document.createElement('a');
    a.className = 'external-doc-link';
    a.id = `api-doc-link-${idx}`;
    a.href = doc.url;
    a.target = '_blank';
    a.rel = 'noopener noreferrer';
    a.textContent = `${doc.label} ↗`;
    els.selectedDocLinks.appendChild(a);
  });
}

function renderAuthAndParams(pg, api) {
  const auth = state.authPerPg[pg.id];
  const envMode = state.envPerPg[pg.id];
  const secretInputType = state.showSecrets ? 'text' : 'password';
  els.toggleSecretBtn.textContent = state.showSecrets ? '인증키 숨김' : '인증키 표시';

  let authHtml = '';
  if (state.targetMode === 'MOCK') {
    authHtml += `
      <div class="field-group">
        <label class="field-label" for="simulate-outcome-select">Mock PG 응답 시뮬레이션</label>
        <select id="simulate-outcome-select" class="field-select">
          <option value="SUCCESS" ${state.simulateOutcome === 'SUCCESS' ? 'selected' : ''}>정상 승인/조회 응답 (2xx)</option>
          <option value="ERROR_4XX" ${state.simulateOutcome === 'ERROR_4XX' ? 'selected' : ''}>PG 비즈니스 오류 시뮬레이션 (4xx · ExternalApiException)</option>
          <option value="ERROR_5XX" ${state.simulateOutcome === 'ERROR_5XX' ? 'selected' : ''}>PG 서버 오류 시뮬레이션 (5xx · 미확정 대사)</option>
        </select>
      </div>
    `;
  } else if (pg.separateEnvironmentUrls) {
    authHtml += `
      <div class="field-group">
        <label class="field-label" for="endpoint-env-select">대상 엔드포인트 환경 (Sandbox / Live)</label>
        <select id="endpoint-env-select" class="field-select">
          <option value="SANDBOX" ${envMode === 'SANDBOX' ? 'selected' : ''}>SANDBOX (테스트) — ${escapeHtml(pg.defaultSandboxBaseUrl)}</option>
          <option value="LIVE" ${envMode === 'LIVE' ? 'selected' : ''}>LIVE (운영) — ${escapeHtml(pg.defaultLiveBaseUrl)}</option>
          <option value="CUSTOM" ${envMode === 'CUSTOM' ? 'selected' : ''}>직접 입력 (Custom HTTPS Base URL)</option>
        </select>
      </div>
    `;
    if (pg.id === 'checkoutcom' && envMode !== 'CUSTOM') {
      authHtml += `
        <div class="field-group">
          <label class="field-label" for="cko-subdomain-input">체크아웃닷컴 서브도메인 Prefix (선택)</label>
          <input id="cko-subdomain-input" type="text" class="field-input" value="${escapeHtml(state.subdomainPerPg[pg.id])}" placeholder="예: merchant01 (공백 시 기본 도메인)" />
        </div>
      `;
    }
    if (pg.id === 'naverpay' && envMode !== 'CUSTOM') {
      authHtml += `
        <div class="field-group">
          <label class="field-label" for="cko-subdomain-input">네이버페이 파트너 경로 Prefix (선택)</label>
          <input id="cko-subdomain-input" type="text" class="field-input" value="${escapeHtml(state.subdomainPerPg[pg.id])}" placeholder="기본값: naverpay-partner" />
        </div>
      `;
    }
    if (envMode === 'CUSTOM') {
      authHtml += `
        <div class="field-group">
          <label class="field-label" for="live-baseurl-input">직접 입력 HTTPS Base URL</label>
          <input id="live-baseurl-input" type="url" class="field-input" value="${escapeHtml(state.customBaseUrlPerPg[pg.id])}" placeholder="https://..." />
        </div>
      `;
    } else {
      authHtml += `
        <div class="field-group">
          <label class="field-label" for="resolved-baseurl-preview">활성 엔드포인트 URL (SDK forEnvironment 매핑)</label>
          <input id="resolved-baseurl-preview" type="text" readonly class="field-input readonly-url" value="${escapeHtml(computeDisplayTargetUrl(pg))}" />
        </div>
      `;
    }
  } else {
    authHtml += `
      <div class="field-group">
        <label class="field-label" for="endpoint-env-select">엔드포인트 URL 구성 (단일 엔드포인트 PG)</label>
        <select id="endpoint-env-select" class="field-select">
          <option value="SINGLE" ${envMode !== 'CUSTOM' ? 'selected' : ''}>단일 공식 URL (${escapeHtml(pg.defaultLiveBaseUrl)} · test_/live_ 인증키로 구분)</option>
          <option value="CUSTOM" ${envMode === 'CUSTOM' ? 'selected' : ''}>직접 입력 (Custom HTTPS Base URL)</option>
        </select>
      </div>
    `;
    if (envMode === 'CUSTOM') {
      authHtml += `
        <div class="field-group">
          <label class="field-label" for="live-baseurl-input">직접 입력 HTTPS Base URL</label>
          <input id="live-baseurl-input" type="url" class="field-input" value="${escapeHtml(state.customBaseUrlPerPg[pg.id])}" placeholder="https://..." />
        </div>
      `;
    }
  }

  if (pg.authType === 'BASIC_SECRET_ONLY') {
    authHtml += `
      <div class="field-group">
        <label class="field-label" for="auth-username-input">BasicAuth Secret Key</label>
        <input id="auth-username-input" type="${secretInputType}" class="field-input" value="${escapeHtml(auth.username)}" placeholder="${escapeHtml(pg.authHint)}" />
      </div>
    `;
  } else if (pg.authType === 'BASIC_USER_PASS') {
    authHtml += `
      <div class="field-group">
        <label class="field-label" for="auth-username-input">BasicAuth Username</label>
        <input id="auth-username-input" type="text" class="field-input" value="${escapeHtml(auth.username)}" />
      </div>
      <div class="field-group">
        <label class="field-label" for="auth-password-input">BasicAuth Password</label>
        <input id="auth-password-input" type="${secretInputType}" class="field-input" value="${escapeHtml(auth.password)}" />
      </div>
    `;
  } else if (pg.authType === 'NAVER_HEADERS') {
    authHtml += `
      <div class="field-group">
        <label class="field-label" for="auth-username-input">X-Naver-Client-Id</label>
        <input id="auth-username-input" type="text" class="field-input" value="${escapeHtml(auth.username)}" />
      </div>
      <div class="field-group">
        <label class="field-label" for="auth-password-input">X-Naver-Client-Secret</label>
        <input id="auth-password-input" type="${secretInputType}" class="field-input" value="${escapeHtml(auth.password)}" />
      </div>
      <div class="field-group">
        <label class="field-label" for="auth-extra-header-input">${escapeHtml(pg.extraAuthHeaderName || 'X-NaverPay-Chain-Id')} (선택)</label>
        <input id="auth-extra-header-input" type="text" class="field-input" value="${escapeHtml(auth.extraHeaderValue)}" placeholder="${escapeHtml(pg.extraAuthHeaderPlaceholder || '')}" />
      </div>
    `;
  } else if (pg.authType === 'PAYPAL_HYBRID') {
    if (api.id === 'paypal.issueToken') {
      authHtml += `
        <div class="field-group">
          <label class="field-label" for="auth-username-input">PayPal Client ID (BasicAuth)</label>
          <input id="auth-username-input" type="text" class="field-input" value="${escapeHtml(auth.username)}" />
        </div>
        <div class="field-group">
          <label class="field-label" for="auth-password-input">PayPal Client Secret (BasicAuth)</label>
          <input id="auth-password-input" type="${secretInputType}" class="field-input" value="${escapeHtml(auth.password)}" />
        </div>
      `;
    } else {
      authHtml += `
        <div class="field-group">
          <label class="field-label" for="auth-bearer-input">OAuth2 Bearer Access Token</label>
          <input id="auth-bearer-input" type="${secretInputType}" class="field-input" value="${escapeHtml(auth.bearerToken)}" />
        </div>
        <div class="field-group">
          <label class="field-label" for="auth-extra-header-input">${escapeHtml(pg.extraAuthHeaderName || 'PayPal-Partner-Attribution-Id')} (선택)</label>
          <input id="auth-extra-header-input" type="text" class="field-input" value="${escapeHtml(auth.extraHeaderValue)}" placeholder="${escapeHtml(pg.extraAuthHeaderPlaceholder || '')}" />
        </div>
      `;
    }
  } else if (pg.authType === 'BEARER' || pg.authType === 'BEARER_WITH_CONNECT') {
    authHtml += `
      <div class="field-group">
        <label class="field-label" for="auth-bearer-input">BearerAuth Secret Key / Token</label>
        <input id="auth-bearer-input" type="${secretInputType}" class="field-input" value="${escapeHtml(auth.bearerToken)}" />
      </div>
    `;
    if (pg.extraAuthHeaderName) {
      authHtml += `
        <div class="field-group">
          <label class="field-label" for="auth-extra-header-input">${escapeHtml(pg.extraAuthHeaderName)} (선택)</label>
          <input id="auth-extra-header-input" type="text" class="field-input" value="${escapeHtml(auth.extraHeaderValue)}" placeholder="${escapeHtml(pg.extraAuthHeaderPlaceholder || '')}" />
        </div>
      `;
    }
  }
  els.authFieldsContainer.innerHTML = authHtml;

  const simSelect = document.getElementById('simulate-outcome-select');
  if (simSelect) {
    simSelect.addEventListener('change', (e) => {
      state.simulateOutcome = e.target.value;
    });
  }
  const envSelect = document.getElementById('endpoint-env-select');
  if (envSelect) {
    envSelect.addEventListener('change', (e) => {
      state.envPerPg[pg.id] = e.target.value;
      renderAuthAndParams(pg, api);
      syncExistingWorldpayHateoasInputs(pg);
    });
  }
  const subdomainInput = document.getElementById('cko-subdomain-input');
  if (subdomainInput) {
    subdomainInput.addEventListener('input', (e) => {
      state.subdomainPerPg[pg.id] = e.target.value;
      const previewEl = document.getElementById('resolved-baseurl-preview');
      if (previewEl) previewEl.value = computeDisplayTargetUrl(pg);
    });
  }
  const baseUrlInput = document.getElementById('live-baseurl-input');
  if (baseUrlInput) {
    baseUrlInput.addEventListener('input', (e) => {
      state.customBaseUrlPerPg[pg.id] = e.target.value;
    });
  }
  const userEl = document.getElementById('auth-username-input');
  if (userEl) userEl.addEventListener('input', (e) => { auth.username = e.target.value; });
  const passEl = document.getElementById('auth-password-input');
  if (passEl) passEl.addEventListener('input', (e) => { auth.password = e.target.value; });
  const bearerEl = document.getElementById('auth-bearer-input');
  if (bearerEl) bearerEl.addEventListener('input', (e) => { auth.bearerToken = e.target.value; });
  const extraHeaderEl = document.getElementById('auth-extra-header-input');
  if (extraHeaderEl) extraHeaderEl.addEventListener('input', (e) => { auth.extraHeaderValue = e.target.value; });

  // Path params, Idempotency-Key & extra param
  let paramHtml = '';
  (api.pathParams || []).forEach((pp) => {
    const initialVal = pp.actionHref
      ? adaptWorldpayHateoasSampleOrigin(pg, pp.defaultValue)
      : pp.defaultValue;
    paramHtml += `
      <div class="field-group ${pp.actionHref ? 'full-width' : ''}">
        <label class="field-label" for="path-param-${escapeHtml(pp.name)}">${escapeHtml(pp.label)}</label>
        <input
          id="path-param-${escapeHtml(pp.name)}"
          data-param-name="${escapeHtml(pp.name)}"
          type="text"
          class="field-input path-param-input"
          value="${escapeHtml(initialVal)}"
        />
      </div>
    `;
  });

  if (api.supportsIdempotency) {
    const defaultIdem = `idem-${pg.id}-${Date.now().toString().slice(-6)}`;
    paramHtml += `
      <div class="field-group">
        <label class="field-label" for="idempotency-key-input">${escapeHtml(api.idempotencyHeaderName)} (선택)</label>
        <div class="input-with-btn">
          <input id="idempotency-key-input" type="text" class="field-input" value="${escapeHtml(defaultIdem)}" placeholder="공백 시 헤더 미전송" />
          <button type="button" class="mini-btn" id="gen-idem-uuid-btn">UUID 생성</button>
        </div>
      </div>
    `;
  }

  if (api.extraParamName) {
    paramHtml += `
      <div class="field-group">
        <label class="field-label" for="extra-param-input">${escapeHtml(api.extraParamLabel)}</label>
        <input id="extra-param-input" type="text" class="field-input" value="${escapeHtml(api.extraParamPlaceholder || '')}" />
      </div>
    `;
  }

  els.paramFieldsContainer.innerHTML = paramHtml;
  els.paramFieldsContainer.classList.toggle('hidden', paramHtml.length === 0);

  const genUuidBtn = document.getElementById('gen-idem-uuid-btn');
  if (genUuidBtn) {
    genUuidBtn.addEventListener('click', () => {
      const idemInput = document.getElementById('idempotency-key-input');
      if (idemInput) idemInput.value = generateUuid();
    });
  }
}

function renderPresetsAndEditor(api) {
  els.requestDtoBadge.textContent = api.requestDtoName
    ? `${api.requestDtoName}${api.optionalRequestBody ? ' (선택)' : ''}`
    : '요청 본문 없음 (No Body)';

  if (!api.hasRequestBody) {
    els.presetBar.classList.add('hidden');
    els.editorBodyWrap.classList.add('hidden');
    els.bodylessNotice.classList.remove('hidden');
    els.requestJsonEditor.value = '';
    els.jsonValidityBadge.textContent = 'No Body';
    els.jsonValidityBadge.className = 'json-validity valid';
    els.formatJsonBtn.disabled = true;
    els.resetJsonBtn.disabled = true;
    return;
  }

  els.editorBodyWrap.classList.remove('hidden');
  els.bodylessNotice.classList.add('hidden');
  els.formatJsonBtn.disabled = false;
  els.resetJsonBtn.disabled = false;

  const presets = api.presets || [];
  if (presets.length > 0) {
    els.presetBar.classList.remove('hidden');
    els.presetBar.innerHTML = '<span class="preset-label">요청 시나리오 프리셋:</span>';
    presets.forEach((preset) => {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.id = `preset-btn-${preset.id}`;
      btn.className = `preset-chip${preset.id === state.selectedPresetId ? ' active' : ''}`;
      btn.title = preset.description || '';
      btn.textContent = preset.label;
      btn.addEventListener('click', () => {
        state.selectedPresetId = preset.id;
        renderPresetsAndEditor(api);
      });
      els.presetBar.appendChild(btn);
    });
    const activePreset = presets.find((p) => p.id === state.selectedPresetId) || presets[0];
    els.requestJsonEditor.value = activePreset.json || '';
  } else {
    els.presetBar.classList.add('hidden');
    els.requestJsonEditor.value = '{}';
  }

  updateEditorLineNumbersAndValidate();
}

function updateEditorLineNumbersAndValidate() {
  const api = currentApi();
  const raw = els.requestJsonEditor.value;
  const lineCount = Math.max(1, raw.split('\n').length);
  let linesHtml = '';
  for (let i = 1; i <= lineCount; i++) {
    linesHtml += i + (i < lineCount ? '\n' : '');
  }
  els.editorLineNumbers.textContent = linesHtml;

  if (!api || !api.hasRequestBody) {
    return true;
  }
  if (raw.trim() === '' && api.optionalRequestBody) {
    els.jsonValidityBadge.textContent = '무바디 호출 (Optional Empty)';
    els.jsonValidityBadge.className = 'json-validity valid';
    return true;
  }
  try {
    JSON.parse(raw);
    els.jsonValidityBadge.textContent = '유효한 JSON';
    els.jsonValidityBadge.className = 'json-validity valid';
    return true;
  } catch (err) {
    els.jsonValidityBadge.textContent = 'JSON 문법 오류';
    els.jsonValidityBadge.className = 'json-validity invalid';
    return false;
  }
}

async function executeCurrentApi() {
  const pg = currentPg();
  const api = currentApi();
  if (!pg || !api) return;

  if (api.hasRequestBody) {
    const raw = els.requestJsonEditor.value.trim();
    if (!(raw === '' && api.optionalRequestBody)) {
      try {
        JSON.parse(raw);
      } catch (err) {
        renderLocalJsonSyntaxError(err);
        return;
      }
    }
  }

  const pathParams = {};
  document.querySelectorAll('.path-param-input').forEach((input) => {
    pathParams[input.dataset.paramName] = input.value;
  });

  const idemEl = document.getElementById('idempotency-key-input');
  const extraEl = document.getElementById('extra-param-input');
  const envMode = state.envPerPg[pg.id];
  const isLiveTarget = state.targetMode === 'LIVE';

  const payload = {
    pgId: pg.id,
    apiId: api.id,
    targetMode: state.targetMode,
    endpointEnvironment: isLiveTarget && envMode !== 'SINGLE' ? envMode : null,
    subdomainPrefix: (isLiveTarget && (pg.id === 'checkoutcom' || pg.id === 'naverpay') && envMode !== 'CUSTOM')
      ? ((state.subdomainPerPg[pg.id] || '').trim() || null)
      : null,
    simulateOutcome: state.simulateOutcome,
    baseUrlOverride: (isLiveTarget && envMode === 'CUSTOM') ? state.customBaseUrlPerPg[pg.id] : null,
    auth: state.authPerPg[pg.id],
    pathParams,
    idempotencyKey: idemEl ? idemEl.value : null,
    extraParam: extraEl ? extraEl.value : null,
    requestJson: api.hasRequestBody ? els.requestJsonEditor.value : null
  };

  els.sendRequestBtn.disabled = true;
  els.sendRequestBtnLabel.textContent = 'SDK 호출 실행 중...';

  try {
    const res = await fetch('/api/playground/execute', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload)
    });
    const result = await res.json();
    state.lastResult = result;
    recordHistory(pg, api, payload, result);
    renderExecutionResult(result);
  } catch (networkErr) {
    els.responseStatusPill.className = 'status-pill status-TRANSPORT_ERROR';
    els.responseStatusPill.textContent = '네트워크 오류';
    els.responseJsonViewer.textContent = String(networkErr);
  } finally {
    els.sendRequestBtn.disabled = false;
    els.sendRequestBtnLabel.textContent = 'API 요청 실행 (Send Request)';
  }
}

function renderLocalJsonSyntaxError(err) {
  els.responseStatusPill.className = 'status-pill status-VALIDATION_ERROR';
  els.responseStatusPill.textContent = 'JSON 문법 오류';
  els.responseJavaTypeChip.textContent = 'Client JSON Parse';
  els.responseLatencyChip.textContent = '0 ms';
  els.responseJsonViewer.textContent =
    `요청 JSON 에디터에 문법 오류가 있습니다. 수정 후 다시 실행해 주세요.\n\n${err.message}`;
  switchInspectorTab('response');
}

function renderExecutionResult(result) {
  els.responseStatusPill.className = `status-pill status-${result.outcomeType}`;
  const labelMap = {
    SUCCESS: `${result.statusCode} OK · SDK 성공`,
    PG_API_ERROR: `${result.statusCode} · ${result.javaReturnOrExceptionType}`,
    TRANSPORT_ERROR: `전송 장애 · ${result.javaReturnOrExceptionType}`,
    VALIDATION_ERROR: `Fail-Fast 검증 차단 · ${result.javaReturnOrExceptionType}`
  };
  els.responseStatusPill.textContent = labelMap[result.outcomeType] || result.outcomeType;
  els.responseJavaTypeChip.textContent = result.javaReturnOrExceptionType || '-';
  const targetDetail = result.targetMode === 'LIVE'
    ? `${result.resolvedEnvironment || 'LIVE'} · ${result.effectiveBaseUrl || ''}`
    : result.targetMode;
  els.responseLatencyChip.textContent = `${result.durationMs} ms · ${targetDetail}`;

  const prettyResponse = JSON.stringify(result.responseJson, null, 2);
  els.responseJsonViewer.innerHTML = highlightJson(prettyResponse);

  if (result.sdkMaskedLogs && result.sdkMaskedLogs.length > 0) {
    els.sdkLogsViewer.innerHTML = highlightLogMasks(result.sdkMaskedLogs.join('\n\n'));
  } else {
    els.sdkLogsViewer.textContent = '// HTTP 전송 이전에 Fail-Fast 검증에서 차단되어 네트워크 로그가 발생하지 않았습니다.';
  }

  if (result.capturedMockWire) {
    const w = result.capturedMockWire;
    const wireSummary = [
      `${w.method} ${w.path}${w.queryString ? '?' + w.queryString : ''}`,
      `Content-Type: ${w.contentType || '(none)'}`,
      `Headers (Masked): ${JSON.stringify(w.headers, null, 2)}`,
      '',
      '--- Outbound Wire Body Sent by PGInterface SDK ---',
      w.rawBody || '(empty body)'
    ].join('\n');
    els.wirePayloadViewer.innerHTML = highlightLogMasks(wireSummary);
  } else {
    els.wirePayloadViewer.textContent =
      state.targetMode === 'LIVE'
        ? '// 실제 외부 PG(LIVE) 모드에서는 [SDK 마스킹 로그 (Zero-Leak)] 탭에서 요청·응답 로그를 확인하세요.'
        : '// 캡처된 와이어 페이로드가 없습니다.';
  }

  els.dtoToStringValue.innerHTML = highlightLogMasks(result.dtoToString || '-');
}

function recordHistory(pg, api, requestPayload, result) {
  state.history.unshift({
    timestamp: new Date().toLocaleTimeString('ko-KR', { hour12: false }),
    pgId: pg.id,
    pgName: pg.name,
    apiId: api.id,
    httpMethod: api.httpMethod,
    apiTitle: api.title,
    requestPayload,
    result
  });
  if (state.history.length > 25) {
    state.history.pop();
  }
  els.historyCountBadge.textContent = String(state.history.length);
  renderHistoryList();
}

function renderHistoryList() {
  if (state.history.length === 0) {
    els.historyListContainer.textContent = '아직 실행된 요청 이력이 없습니다.';
    return;
  }
  els.historyListContainer.innerHTML = '';
  state.history.forEach((entry) => {
    const btn = document.createElement('button');
    btn.type = 'button';
    btn.className = 'history-item';
    btn.innerHTML = `
      <span>[${escapeHtml(entry.timestamp)}] <strong>${escapeHtml(entry.pgName)}</strong> · ${escapeHtml(entry.httpMethod)} ${escapeHtml(entry.apiTitle)}</span>
      <span>${escapeHtml(String(entry.result.statusCode))} · ${escapeHtml(String(entry.result.durationMs))}ms</span>
    `;
    btn.addEventListener('click', () => {
      selectPg(entry.pgId);
      selectApi(entry.apiId);
      if (entry.requestPayload.requestJson != null) {
        els.requestJsonEditor.value = entry.requestPayload.requestJson;
        updateEditorLineNumbersAndValidate();
      }
      state.lastResult = entry.result;
      renderExecutionResult(entry.result);
      switchInspectorTab('response');
    });
    els.historyListContainer.appendChild(btn);
  });
}

function switchInspectorTab(tabName) {
  state.activeInspectorTab = tabName;
  document.querySelectorAll('.inspector-tab-btn').forEach((btn) => {
    btn.classList.toggle('active', btn.dataset.tab === tabName);
  });
  ['response', 'logs', 'wire', 'history'].forEach((panel) => {
    document
      .getElementById(`inspector-panel-${panel}`)
      .classList.toggle('hidden', panel !== tabName);
  });
}

function setTargetMode(mode) {
  state.targetMode = mode;
  els.modeMockBtn.classList.toggle('active', mode === 'MOCK');
  els.modeLiveBtn.classList.toggle('active', mode === 'LIVE');
  const pg = currentPg();
  const api = currentApi();
  if (pg && api) {
    renderAuthAndParams(pg, api);
  }
}

// Event Listeners
els.modeMockBtn.addEventListener('click', () => setTargetMode('MOCK'));
els.modeLiveBtn.addEventListener('click', () => setTargetMode('LIVE'));

els.apiFilterInput.addEventListener('input', () => renderApiSidebar());

els.toggleSecretBtn.addEventListener('click', () => {
  state.showSecrets = !state.showSecrets;
  const pg = currentPg();
  const api = currentApi();
  if (pg && api) renderAuthAndParams(pg, api);
});

els.requestJsonEditor.addEventListener('input', updateEditorLineNumbersAndValidate);
els.requestJsonEditor.addEventListener('scroll', () => {
  els.editorLineNumbers.scrollTop = els.requestJsonEditor.scrollTop;
});

els.requestJsonEditor.addEventListener('keydown', (e) => {
  if (e.key === 'Tab') {
    e.preventDefault();
    const start = els.requestJsonEditor.selectionStart;
    const end = els.requestJsonEditor.selectionEnd;
    const val = els.requestJsonEditor.value;
    els.requestJsonEditor.value = val.substring(0, start) + '  ' + val.substring(end);
    els.requestJsonEditor.selectionStart = els.requestJsonEditor.selectionEnd = start + 2;
    updateEditorLineNumbersAndValidate();
  }
  if ((e.ctrlKey || e.metaKey) && e.key === 'Enter') {
    e.preventDefault();
    executeCurrentApi();
  }
});

window.addEventListener('keydown', (e) => {
  if ((e.ctrlKey || e.metaKey) && e.key === 'Enter') {
    e.preventDefault();
    executeCurrentApi();
  }
});

els.formatJsonBtn.addEventListener('click', () => {
  const raw = els.requestJsonEditor.value.trim();
  if (!raw) return;
  try {
    els.requestJsonEditor.value = JSON.stringify(JSON.parse(raw), null, 2);
    updateEditorLineNumbersAndValidate();
  } catch (_) {
    updateEditorLineNumbersAndValidate();
  }
});

els.resetJsonBtn.addEventListener('click', () => {
  const api = currentApi();
  if (api) renderPresetsAndEditor(api);
});

els.copyRequestJsonBtn.addEventListener('click', async () => {
  await navigator.clipboard.writeText(els.requestJsonEditor.value || '');
  els.copyRequestJsonBtn.textContent = '복사됨';
  setTimeout(() => { els.copyRequestJsonBtn.textContent = '복사'; }, 1200);
});

els.copyResponseBtn.addEventListener('click', async () => {
  const text = state.lastResult
    ? JSON.stringify(state.lastResult.responseJson, null, 2)
    : '';
  await navigator.clipboard.writeText(text);
  els.copyResponseBtn.textContent = '복사됨';
  setTimeout(() => { els.copyResponseBtn.textContent = '응답 복사'; }, 1200);
});

els.sendRequestBtn.addEventListener('click', executeCurrentApi);

document.querySelectorAll('.inspector-tab-btn').forEach((btn) => {
  btn.addEventListener('click', () => switchInspectorTab(btn.dataset.tab));
});

initCatalog();
