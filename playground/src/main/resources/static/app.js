const KR_PG_IDS = new Set(['tosspayments', 'naverpay']);

const state = {
  catalog: [],
  activeView: 'HUB', // 'HUB' | 'WORKSPACE'
  hubFilter: 'ALL',  // 'ALL' | 'KR' | 'GLOBAL' | 'URL_SEP'
  hubSearch: '',
  selectedPgId: null,
  selectedApiId: null,
  selectedPresetId: null,
  wpgEditorFormat: 'XML', // 'XML' | 'JSON'
  activeRequestTab: 'body', // 'body' | 'params' | 'spec'
  activeInspectorTab: 'response', // 'xml' | 'response' | 'logs' | 'wire' | 'history'
  drawerOpen: false,
  drawerPgId: null,
  targetMode: 'MOCK',
  simulateOutcome: 'SUCCESS',
  showSecrets: false,
  authPerPg: {},
  envPerPg: {},
  subdomainPerPg: {},
  customBaseUrlPerPg: {},
  lastIssuedPayPalToken: null,
  lastResult: null,
  history: []
};

const els = {
  // Topbar
  backToHubBtn: document.getElementById('back-to-hub-btn'),
  catalogStatsLabel: document.getElementById('catalog-stats-label'),
  workspaceContextBar: document.getElementById('workspace-context-bar'),
  pgQuickSelect: document.getElementById('pg-quick-select'),
  pgPortalDocLink: document.getElementById('pg-portal-doc-link'),
  openEnvDrawerBtn: document.getElementById('open-env-drawer-btn'),
  envStatusDot: document.getElementById('env-status-dot'),
  envStatusSummary: document.getElementById('env-status-summary'),

  // Views
  hubView: document.getElementById('hub-view'),
  workspaceView: document.getElementById('workspace-view'),

  // Hub controls
  hubSearchInput: document.getElementById('hub-search-input'),
  pgCardsGrid: document.getElementById('pg-cards-grid'),

  // Workspace Left Sidebar
  apiFilterInput: document.getElementById('api-filter-input'),
  apiListContainer: document.getElementById('api-list-container'),

  // Workspace Center Request Pane
  selectedMethodBadge: document.getElementById('selected-method-badge'),
  selectedEndpointPath: document.getElementById('selected-endpoint-path'),
  selectedApiTitle: document.getElementById('selected-api-title'),
  sendRequestBtn: document.getElementById('send-request-btn'),
  sendRequestBtnLabel: document.getElementById('send-request-btn-label'),
  reqTabBody: document.getElementById('req-tab-body'),
  paramsCountBadge: document.getElementById('params-count-badge'),

  reqPanelBody: document.getElementById('req-panel-body'),
  reqPanelParams: document.getElementById('req-panel-params'),
  reqPanelSpec: document.getElementById('req-panel-spec'),

  inlineParamHint: document.getElementById('inline-param-hint'),
  inlineParamSummary: document.getElementById('inline-param-summary'),
  jumpToParamsTabBtn: document.getElementById('jump-to-params-tab-btn'),

  presetBar: document.getElementById('preset-bar'),
  editorToolbar: document.getElementById('editor-toolbar'),
  wpgFormatToggle: document.getElementById('wpg-format-toggle'),
  wpgFmtXmlBtn: document.getElementById('wpg-fmt-xml-btn'),
  wpgFmtJsonBtn: document.getElementById('wpg-fmt-json-btn'),
  requestDtoBadge: document.getElementById('request-dto-badge'),
  jsonValidityBadge: document.getElementById('json-validity-badge'),
  formatJsonBtn: document.getElementById('format-json-btn'),
  resetJsonBtn: document.getElementById('reset-json-btn'),
  copyRequestJsonBtn: document.getElementById('copy-request-json-btn'),
  editorBodyWrap: document.getElementById('editor-body-wrap'),
  editorLineNumbers: document.getElementById('editor-line-numbers'),
  requestJsonEditor: document.getElementById('request-json-editor'),
  bodylessNotice: document.getElementById('bodyless-notice'),
  bodylessOpenParamsBtn: document.getElementById('bodyless-open-params-btn'),

  paramFieldsContainer: document.getElementById('param-fields-container'),
  paramsAuthSummaryText: document.getElementById('params-auth-summary-text'),
  openDrawerFromParamsBtn: document.getElementById('open-drawer-from-params-btn'),

  specApiTitle: document.getElementById('spec-api-title'),
  selectedApiDesc: document.getElementById('selected-api-desc'),
  selectedJavaSignature: document.getElementById('selected-java-signature'),
  specRequestDto: document.getElementById('spec-request-dto'),
  specResponseDto: document.getElementById('spec-response-dto'),
  selectedDocLinks: document.getElementById('selected-doc-links'),

  // Workspace Right Response Pane
  responseStatusPill: document.getElementById('response-status-pill'),
  responseJavaTypeChip: document.getElementById('response-java-type-chip'),
  responseLatencyChip: document.getElementById('response-latency-chip'),
  copyResponseBtn: document.getElementById('copy-response-btn'),
  paypalTokenBanner: document.getElementById('paypal-token-banner'),
  applyPaypalTokenBtn: document.getElementById('apply-paypal-token-btn'),
  tabBtnXml: document.getElementById('tab-btn-xml'),
  responseXmlViewer: document.getElementById('response-xml-viewer'),
  responseJsonViewer: document.getElementById('response-json-viewer'),
  sdkLogsViewer: document.getElementById('sdk-logs-viewer'),
  wirePayloadViewer: document.getElementById('wire-payload-viewer'),
  historyListContainer: document.getElementById('history-list-container'),
  historyCountBadge: document.getElementById('history-count-badge'),
  dtoToStringValue: document.getElementById('dto-tostring-value'),

  // Right Slide-over Drawer
  drawerBackdrop: document.getElementById('drawer-backdrop'),
  envAuthDrawer: document.getElementById('env-auth-drawer'),
  closeEnvDrawerBtn: document.getElementById('close-env-drawer-btn'),
  doneEnvDrawerBtn: document.getElementById('done-env-drawer-btn'),
  resetPgAuthBtn: document.getElementById('reset-pg-auth-btn'),
  modeMockBtn: document.getElementById('mode-mock-btn'),
  modeLiveBtn: document.getElementById('mode-live-btn'),
  toggleSecretBtn: document.getElementById('toggle-secret-visibility-btn'),
  drawerPgSelect: document.getElementById('drawer-pg-select'),
  drawerEnvFieldsContainer: document.getElementById('drawer-env-fields-container'),
  drawerAuthFieldsContainer: document.getElementById('drawer-auth-fields-container')
};

/* ==========================================================================
   Helpers, XML/JSON Validation & Syntax Highlighting
   ========================================================================== */
function findPg(pgId) {
  return state.catalog.find((p) => p.id === pgId) || null;
}

function currentPg() {
  return findPg(state.selectedPgId);
}

function currentApi() {
  const pg = currentPg();
  if (!pg) return null;
  return pg.apis.find((a) => a.id === state.selectedApiId) || null;
}

function drawerPg() {
  return findPg(state.drawerPgId) || currentPg() || state.catalog[0] || null;
}

function isWpgPg(pg = currentPg()) {
  return Boolean(pg && pg.id === 'worldpaywpg');
}

function isXmlEditorActive(pg = currentPg()) {
  return isWpgPg(pg) && state.wpgEditorFormat === 'XML';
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
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function highlightJson(jsonText) {
  const escaped = String(jsonText ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;');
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
    if (/true|false|null/.test(match)) {
      return `<span class="tok-bool">${match}</span>`;
    }
    return `<span class="tok-num">${match}</span>`;
  });
}

function highlightXml(xmlText) {
  const raw = String(xmlText ?? '');
  const tokenRe = /(<!--[\s\S]*?-->|<\?xml[\s\S]*?\?>|<!DOCTYPE[\s\S]*?>|<\/?[A-Za-z0-9_:-]+|\s+[A-Za-z0-9_:-]+=|"[^"]*"|\/?>|\[MASKED\])/g;
  let result = '';
  let lastIdx = 0;
  let m;
  while ((m = tokenRe.exec(raw)) !== null) {
    if (m.index > lastIdx) {
      result += escapeHtml(raw.slice(lastIdx, m.index));
    }
    const tok = m[0];
    if (tok === '[MASKED]') {
      result += '<span class="tok-masked">[MASKED]</span>';
    } else if (tok.startsWith('<!--') || tok.startsWith('<?xml') || tok.startsWith('<!DOCTYPE')) {
      result += `<span class="tok-xml-meta">${escapeHtml(tok)}</span>`;
    } else if (tok.startsWith('<') || tok === '>' || tok === '/>') {
      result += `<span class="tok-xml-tag">${escapeHtml(tok)}</span>`;
    } else if (tok.startsWith('"')) {
      const inner = tok.includes('[MASKED]')
        ? escapeHtml(tok).replace(/\[MASKED\]/g, '<span class="tok-masked">[MASKED]</span>')
        : escapeHtml(tok);
      result += `<span class="tok-str">${inner}</span>`;
    } else if (tok.endsWith('=')) {
      result += `<span class="tok-xml-attr">${escapeHtml(tok)}</span>`;
    } else {
      result += escapeHtml(tok);
    }
    lastIdx = tokenRe.lastIndex;
  }
  if (lastIdx < raw.length) {
    result += escapeHtml(raw.slice(lastIdx));
  }
  return result;
}

function highlightLogMasks(rawText) {
  const escaped = String(rawText ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;');
  return escaped.replace(/\[MASKED\]/g, '<span class="tok-masked">[MASKED]</span>');
}

function parseBrowserXml(rawXml) {
  const trimmed = (rawXml || '').trim();
  if (!trimmed.startsWith('<')) {
    return { ok: false, error: 'XML 문서는 < 로 시작해야 합니다.' };
  }
  const withoutDoctype = trimmed.replace(/<!DOCTYPE[^>]*>/i, '');
  const doc = new DOMParser().parseFromString(withoutDoctype, 'application/xml');
  const parserErr = doc.querySelector('parsererror');
  if (parserErr) {
    return { ok: false, error: parserErr.textContent || 'XML 문법 오류' };
  }
  if (!doc.documentElement || doc.documentElement.tagName !== 'paymentService') {
    return { ok: false, error: '루트 요소는 <paymentService>여야 합니다.' };
  }
  return { ok: true, doc };
}

function formatXmlString(rawXml) {
  const parsed = parseBrowserXml(rawXml);
  if (!parsed.ok) return rawXml;

  function serializeNode(node, depth) {
    const pad = '  '.repeat(depth);
    if (node.nodeType === Node.ELEMENT_NODE) {
      let attrs = '';
      for (const attr of Array.from(node.attributes)) {
        attrs += ` ${attr.name}="${escapeHtml(attr.value)}"`;
      }
      const elemChildren = Array.from(node.childNodes).filter(
        (c) => c.nodeType === Node.ELEMENT_NODE || (c.nodeType === Node.TEXT_NODE && c.textContent.trim() !== '')
      );
      if (elemChildren.length === 0) {
        return `${pad}<${node.tagName}${attrs}/>`;
      }
      if (elemChildren.length === 1 && elemChildren[0].nodeType === Node.TEXT_NODE) {
        const txt = escapeHtml(elemChildren[0].textContent.trim());
        return `${pad}<${node.tagName}${attrs}>${txt}</${node.tagName}>`;
      }
      const inner = elemChildren.map((c) => serializeNode(c, depth + 1)).join('\n');
      return `${pad}<${node.tagName}${attrs}>\n${inner}\n${pad}</${node.tagName}>`;
    }
    if (node.nodeType === Node.TEXT_NODE) {
      return `${pad}${escapeHtml(node.textContent.trim())}`;
    }
    return '';
  }

  const lines = ['<?xml version="1.0" encoding="UTF-8"?>'];
  if (/<!DOCTYPE\s+paymentService/i.test(rawXml)) {
    lines.push('<!DOCTYPE paymentService PUBLIC "-//WorldPay//DTD WorldPay PaymentService v1//EN" "http://dtd.worldpay.com/paymentService_v1.dtd">');
  }
  lines.push(serializeNode(parsed.doc.documentElement, 0));
  return lines.join('\n');
}

function computeDisplayTargetUrl(pg) {
  if (!pg) return '';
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
  if (!pg || pg.id !== 'worldpayaccess' || state.targetMode !== 'LIVE' || !rawValue) {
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
  if (!pg || pg.id !== 'worldpayaccess' || state.targetMode !== 'LIVE') return;
  document.querySelectorAll('.path-param-input').forEach((input) => {
    input.value = adaptWorldpayHateoasSampleOrigin(pg, input.value);
  });
  updateInlineParamHint();
}

function buildDefaultAuthForPg(pg) {
  const defaultExtra =
    pg.id === 'stripe' ? 'acct_1PlaygroundConnect'
      : (pg.id === 'naverpay' ? 'chain_kr_01'
        : (pg.id === 'paypal' ? 'EBP_MP_BN_CODE' : ''));
  return {
    username: pg.defaultMockUsername || '',
    password: pg.defaultMockPassword || '',
    bearerToken: pg.defaultMockBearerToken || '',
    extraHeaderValue: defaultExtra
  };
}

/* ==========================================================================
   Initialization & Hash Routing (#/ vs #/pg/<pgId>/<apiId>)
   ========================================================================== */
async function initCatalog() {
  const res = await fetch('/api/playground/catalog');
  state.catalog = await res.json();

  const totalClients = new Set();
  let totalApis = 0;

  state.catalog.forEach((pg) => {
    state.authPerPg[pg.id] = buildDefaultAuthForPg(pg);
    state.envPerPg[pg.id] = pg.separateEnvironmentUrls ? 'SANDBOX' : 'SINGLE';
    state.subdomainPerPg[pg.id] = '';
    state.customBaseUrlPerPg[pg.id] = pg.defaultSandboxBaseUrl || pg.defaultLiveBaseUrl || '';
    pg.apis.forEach((api) => {
      totalClients.add(api.clientName);
      totalApis += 1;
    });
  });

  state.drawerPgId = state.catalog[0]?.id || null;

  els.catalogStatsLabel.textContent =
    `${state.catalog.length} PGs · ${totalClients.size} Clients · ${totalApis} APIs`;

  populatePgSelects();
  updateHubFilterCounts();
  syncRouteFromHash();
}

function populatePgSelects() {
  const optionsHtml = state.catalog
    .map((pg) => `<option value="${escapeHtml(pg.id)}">${escapeHtml(pg.name)} (${pg.apis.length} APIs)</option>`)
    .join('');
  els.pgQuickSelect.innerHTML = optionsHtml;
  els.drawerPgSelect.innerHTML = optionsHtml;
}

function updateHubFilterCounts() {
  const allCount = state.catalog.length;
  const krCount = state.catalog.filter((p) => KR_PG_IDS.has(p.id)).length;
  const globalCount = allCount - krCount;
  const urlSepCount = state.catalog.filter((p) => p.separateEnvironmentUrls).length;

  document.getElementById('hub-filter-all').textContent = `전체 (${allCount})`;
  document.getElementById('hub-filter-kr').textContent = `국내 PG (${krCount})`;
  document.getElementById('hub-filter-global').textContent = `글로벌 PG (${globalCount})`;
  document.getElementById('hub-filter-urlsep').textContent = `Live/Sandbox URL 분리 (${urlSepCount})`;
}

function syncRouteFromHash() {
  const rawHash = (window.location.hash || '').replace(/^#\/?/, '');
  if (rawHash.startsWith('pg/')) {
    const parts = rawHash.split('/');
    const pgId = parts[1];
    const apiId = parts[2] ? decodeURIComponent(parts[2]) : null;
    const pg = findPg(pgId);
    if (pg) {
      openWorkspaceView(pg.id, apiId, false);
      return;
    }
  }
  openHubView(false);
}

function openHubView(pushHash = true) {
  state.activeView = 'HUB';
  if (pushHash && window.location.hash !== '#/') {
    window.location.hash = '#/';
  }

  els.hubView.classList.remove('hidden');
  els.workspaceView.classList.add('hidden');
  els.backToHubBtn.classList.add('hidden');
  els.workspaceContextBar.classList.add('hidden');

  renderHubCards();
  updateEnvStatusBadge();
}

function openWorkspaceView(pgId, apiId = null, pushHash = true) {
  const pg = findPg(pgId);
  if (!pg) return;

  const isPgSwitch = state.selectedPgId !== pg.id;
  state.activeView = 'WORKSPACE';
  state.selectedPgId = pg.id;
  state.drawerPgId = pg.id;

  if (isPgSwitch) {
    els.apiFilterInput.value = '';
  }

  const targetApi = (apiId && pg.apis.find((a) => a.id === apiId)) || pg.apis[0];

  els.hubView.classList.add('hidden');
  els.workspaceView.classList.remove('hidden');
  els.backToHubBtn.classList.remove('hidden');
  els.workspaceContextBar.classList.remove('hidden');

  els.pgQuickSelect.value = pg.id;
  els.drawerPgSelect.value = pg.id;
  els.pgPortalDocLink.href = pg.officialDocsUrl;
  els.pgPortalDocLink.textContent = `${pg.name} 공식 문서 ↗`;

  syncProtocolTabsForPg(pg);

  if (targetApi) {
    const desiredHash = `#/pg/${pg.id}/${encodeURIComponent(targetApi.id)}`;
    if (pushHash && window.location.hash !== desiredHash) {
      window.location.hash = desiredHash;
    }
    selectApi(targetApi.id, false);
  } else {
    renderApiSidebar();
  }

  updateEnvStatusBadge();
}

function syncProtocolTabsForPg(pg) {
  const wpg = isWpgPg(pg);
  els.wpgFormatToggle.classList.toggle('hidden', !wpg);
  els.wpgFmtXmlBtn.classList.toggle('active', state.wpgEditorFormat === 'XML');
  els.wpgFmtJsonBtn.classList.toggle('active', state.wpgEditorFormat === 'JSON');

  els.reqTabBody.textContent = wpg
    ? (state.wpgEditorFormat === 'XML' ? '요청 본문 (XML)' : '요청 본문 (DTO JSON)')
    : '요청 본문 (JSON)';

  els.tabBtnXml.classList.toggle('hidden', !wpg);
  if (wpg && state.activeInspectorTab === 'response') {
    switchInspectorTab('xml');
  } else if (!wpg && state.activeInspectorTab === 'xml') {
    switchInspectorTab('response');
  }
}

/* ==========================================================================
   View 1: PG Catalog Hub
   ========================================================================== */
function renderHubCards() {
  const keyword = (state.hubSearch || '').trim().toLowerCase();

  const filtered = state.catalog.filter((pg) => {
    if (state.hubFilter === 'KR' && !KR_PG_IDS.has(pg.id)) return false;
    if (state.hubFilter === 'GLOBAL' && KR_PG_IDS.has(pg.id)) return false;
    if (state.hubFilter === 'URL_SEP' && !pg.separateEnvironmentUrls) return false;

    if (!keyword) return true;
    const pgHay = `${pg.name} ${pg.koName} ${pg.protocolBadge} ${pg.summary} ${pg.authType}`.toLowerCase();
    if (pgHay.includes(keyword)) return true;
    return pg.apis.some((a) =>
      `${a.title} ${a.methodName} ${a.httpMethod} ${a.endpointPath} ${a.clientName}`.toLowerCase().includes(keyword)
    );
  });

  if (filtered.length === 0) {
    els.pgCardsGrid.innerHTML = `
      <div class="hub-empty-state" style="grid-column: 1 / -1;">
        검색 조건에 일치하는 PG 또는 API가 없습니다. 다른 키워드로 검색해 보세요.
      </div>
    `;
    return;
  }

  els.pgCardsGrid.innerHTML = '';
  filtered.forEach((pg) => {
    const clientSet = new Set(pg.apis.map((a) => a.clientName));
    const matchingApis = keyword
      ? pg.apis.filter((a) =>
        `${a.title} ${a.methodName} ${a.httpMethod} ${a.endpointPath} ${a.clientName}`.toLowerCase().includes(keyword)
      ).slice(0, 3)
      : [];

    const card = document.createElement('article');
    card.className = 'pg-hub-card';
    card.id = `pg-hub-card-${pg.id}`;
    card.tabIndex = 0;
    card.setAttribute('role', 'button');
    card.setAttribute('aria-label', `${pg.name} 워크스페이스 열기`);

    const envTag = pg.separateEnvironmentUrls
      ? '<span class="meta-tag tag-env">Live/Sandbox URL 분리</span>'
      : '<span class="meta-tag">단일 URL · 인증키 구분</span>';

    let matchingHtml = '';
    if (matchingApis.length > 0) {
      const items = matchingApis.map((api) => `
        <button type="button" class="matching-api-jump" data-jump-pg="${escapeHtml(pg.id)}" data-jump-api="${escapeHtml(api.id)}">
          <span class="method-badge method-${escapeHtml(api.httpMethod)}">${escapeHtml(api.httpMethod)}</span>
          <span style="overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">${escapeHtml(api.title)}</span>
        </button>
      `).join('');
      matchingHtml = `<div class="pg-card-matching-apis">${items}</div>`;
    }

    card.innerHTML = `
      <div>
        <div class="pg-card-top">
          <div>
            <h3 class="pg-card-name">${escapeHtml(pg.name)}</h3>
            <span class="pg-card-koname">${escapeHtml(pg.koName)}</span>
          </div>
          <span class="pg-card-count">${clientSet.size} Clients · ${pg.apis.length} APIs</span>
        </div>
        <div class="pg-card-tags">
          <span class="meta-tag">${escapeHtml(pg.protocolBadge)}</span>
          ${envTag}
        </div>
        <p class="pg-card-summary">${escapeHtml(pg.summary)}</p>
        ${matchingHtml}
      </div>
      <div class="pg-card-footer">
        <a class="pg-card-doc-link" href="${escapeHtml(pg.officialDocsUrl)}" target="_blank" rel="noopener noreferrer">
          공식 레퍼런스 ↗
        </a>
        <span class="pg-card-open-cta">워크스페이스 열기 →</span>
      </div>
    `;

    card.addEventListener('click', (e) => {
      if (e.target.closest('.pg-card-doc-link')) return;
      const jumpBtn = e.target.closest('.matching-api-jump');
      if (jumpBtn) {
        e.stopPropagation();
        openWorkspaceView(jumpBtn.dataset.jumpPg, jumpBtn.dataset.jumpApi, true);
        return;
      }
      openWorkspaceView(pg.id, null, true);
    });

    card.addEventListener('keydown', (e) => {
      if ((e.key === 'Enter' || e.key === ' ') && document.activeElement === card) {
        e.preventDefault();
        openWorkspaceView(pg.id, null, true);
      }
    });

    els.pgCardsGrid.appendChild(card);
  });
}

/* ==========================================================================
   View 2: Focused PG Workspace
   ========================================================================== */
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
        <div class="api-item-path">${escapeHtml(api.endpointPath)}</div>
      `;
      btn.addEventListener('click', () => selectApi(api.id, true));
      groupEl.appendChild(btn);
    });

    els.apiListContainer.appendChild(groupEl);
  });
}

function selectApi(apiId, updateUrl = true) {
  const pg = currentPg();
  if (!pg) return;
  const api = pg.apis.find((a) => a.id === apiId);
  if (!api) return;

  state.selectedApiId = api.id;
  state.selectedPresetId = api.presets && api.presets.length > 0 ? api.presets[0].id : null;

  if (updateUrl) {
    const newHash = `#/pg/${pg.id}/${encodeURIComponent(api.id)}`;
    window.history.replaceState(null, '', newHash);
  }

  syncProtocolTabsForPg(pg);
  renderApiSidebar();
  renderEndpointHeaderAndSpec(api);
  renderRequestParams(pg, api);
  renderPresetsAndEditor(api);

  const paramCount = countApiParams(api);
  if (api.hasRequestBody) {
    switchRequestTab('body');
  } else if (paramCount > 0) {
    switchRequestTab('params');
  } else {
    switchRequestTab('spec');
  }
}

function countApiParams(api) {
  if (!api) return 0;
  return (api.pathParams ? api.pathParams.length : 0)
    + (api.supportsIdempotency ? 1 : 0)
    + (api.extraParamName ? 1 : 0);
}

function switchRequestTab(tabName) {
  state.activeRequestTab = tabName;
  document.querySelectorAll('[data-req-tab]').forEach((btn) => {
    btn.classList.toggle('active', btn.dataset.reqTab === tabName);
  });
  els.reqPanelBody.classList.toggle('hidden', tabName !== 'body');
  els.reqPanelParams.classList.toggle('hidden', tabName !== 'params');
  els.reqPanelSpec.classList.toggle('hidden', tabName !== 'spec');
}

function renderEndpointHeaderAndSpec(api) {
  els.selectedMethodBadge.className = `method-badge method-${api.httpMethod}`;
  els.selectedMethodBadge.textContent = api.httpMethod;
  els.selectedEndpointPath.textContent = api.endpointPath;
  els.selectedApiTitle.textContent = `${api.clientName}#${api.methodName} — ${api.title}`;

  els.specApiTitle.textContent = api.title;
  els.selectedApiDesc.textContent = api.description;
  els.selectedJavaSignature.textContent = api.javaSignature;
  els.specRequestDto.textContent = api.requestDtoName
    ? `${api.requestDtoName}${api.optionalRequestBody ? ' (Optional)' : ''}`
    : '없음 (Path / Header 전용)';
  els.specResponseDto.textContent = api.responseDtoName || 'void (204 No Content)';

  els.selectedDocLinks.innerHTML = '';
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

function renderRequestParams(pg, api) {
  const totalCount = countApiParams(api);
  els.paramsCountBadge.textContent = String(totalCount);

  if (totalCount === 0) {
    els.paramFieldsContainer.innerHTML = `
      <div class="params-empty-note">
        이 API는 별도의 URI 경로 변수나 멱등 헤더 파라미터가 없습니다.
      </div>
    `;
    updateInlineParamHint();
    return;
  }

  let paramHtml = '';
  (api.pathParams || []).forEach((pp) => {
    const initialVal = pp.actionHref
      ? adaptWorldpayHateoasSampleOrigin(pg, pp.defaultValue)
      : pp.defaultValue;
    paramHtml += `
      <div class="field-group">
        <label class="field-label" for="path-param-${escapeHtml(pp.name)}">${escapeHtml(pp.label)} (<code>{${escapeHtml(pp.name)}}</code>)</label>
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
        <label class="field-label" for="idempotency-key-input">${escapeHtml(api.idempotencyHeaderName)} 멱등 헤더 (선택)</label>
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

  document.querySelectorAll('.path-param-input').forEach((input) => {
    input.addEventListener('input', updateInlineParamHint);
  });

  const genUuidBtn = document.getElementById('gen-idem-uuid-btn');
  if (genUuidBtn) {
    genUuidBtn.addEventListener('click', () => {
      const idemInput = document.getElementById('idempotency-key-input');
      if (idemInput) idemInput.value = generateUuid();
    });
  }

  updateInlineParamHint();
}

function updateInlineParamHint() {
  const api = currentApi();
  if (!api || !api.hasRequestBody || !api.pathParams || api.pathParams.length === 0) {
    els.inlineParamHint.classList.add('hidden');
    return;
  }
  const pairs = [];
  document.querySelectorAll('.path-param-input').forEach((input) => {
    pairs.push(`${input.dataset.paramName} = ${input.value}`);
  });
  els.inlineParamSummary.textContent = `경로 변수: ${pairs.join(' · ')}`;
  els.inlineParamHint.classList.remove('hidden');
}

function renderPresetsAndEditor(api) {
  const xmlMode = isXmlEditorActive();
  els.requestDtoBadge.textContent = xmlMode
    ? `text/xml · ${api.requestDtoName}`
    : (api.requestDtoName
      ? `${api.requestDtoName}${api.optionalRequestBody ? ' (선택 본문)' : ''}`
      : '요청 본문 없음 (No Body)');

  if (!api.hasRequestBody) {
    els.presetBar.classList.add('hidden');
    els.editorToolbar.classList.add('hidden');
    els.editorBodyWrap.classList.add('hidden');
    els.bodylessNotice.classList.remove('hidden');
    els.bodylessOpenParamsBtn.classList.toggle('hidden', countApiParams(api) === 0);
    els.requestJsonEditor.value = '';
    return;
  }

  els.editorToolbar.classList.remove('hidden');
  els.editorBodyWrap.classList.remove('hidden');
  els.bodylessNotice.classList.add('hidden');
  els.formatJsonBtn.disabled = false;
  els.resetJsonBtn.disabled = false;

  const presets = api.presets || [];
  if (presets.length > 0) {
    els.presetBar.classList.remove('hidden');
    els.presetBar.innerHTML = '<span class="preset-label">시나리오 프리셋:</span>';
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
    els.requestJsonEditor.value = (xmlMode && activePreset.xml)
      ? activePreset.xml
      : (activePreset.json || '');
  } else {
    els.presetBar.classList.add('hidden');
    els.requestJsonEditor.value = xmlMode ? '<paymentService version="1.4"/>' : '{}';
  }

  updateEditorLineNumbersAndValidate();
}

function updateEditorLineNumbersAndValidate() {
  const api = currentApi();
  const raw = els.requestJsonEditor.value;
  const lineCount = Math.max(1, raw.split('\n').length);
  let linesText = '';
  for (let i = 1; i <= lineCount; i++) {
    linesText += i + (i < lineCount ? '\n' : '');
  }
  els.editorLineNumbers.textContent = linesText;

  if (!api || !api.hasRequestBody) {
    return true;
  }
  if (raw.trim() === '' && api.optionalRequestBody) {
    els.jsonValidityBadge.textContent = '무바디 호출 (Optional)';
    els.jsonValidityBadge.className = 'json-validity valid';
    return true;
  }

  if (isXmlEditorActive()) {
    const check = parseBrowserXml(raw);
    if (check.ok) {
      els.jsonValidityBadge.textContent = '유효한 XML';
      els.jsonValidityBadge.className = 'json-validity valid';
      return true;
    }
    els.jsonValidityBadge.textContent = 'XML 문법 오류';
    els.jsonValidityBadge.className = 'json-validity invalid';
    return false;
  }

  try {
    JSON.parse(raw);
    els.jsonValidityBadge.textContent = '유효한 JSON';
    els.jsonValidityBadge.className = 'json-validity valid';
    return true;
  } catch (_) {
    els.jsonValidityBadge.textContent = 'JSON 문법 오류';
    els.jsonValidityBadge.className = 'json-validity invalid';
    return false;
  }
}

/* ==========================================================================
   Slide-Over Drawer: Environment & Auth Settings
   ========================================================================== */
function openEnvDrawer() {
  if (state.activeView === 'WORKSPACE' && state.selectedPgId) {
    state.drawerPgId = state.selectedPgId;
    els.drawerPgSelect.value = state.drawerPgId;
  }
  state.drawerOpen = true;
  renderDrawerContents();
  els.drawerBackdrop.classList.add('open');
  els.envAuthDrawer.classList.add('open');
}

function closeEnvDrawer() {
  state.drawerOpen = false;
  els.drawerBackdrop.classList.remove('open');
  els.envAuthDrawer.classList.remove('open');
  updateEnvStatusBadge();
}

function updateEnvStatusBadge() {
  const pg = currentPg() || drawerPg();
  els.envStatusDot.className = 'env-dot';

  if (state.targetMode === 'MOCK') {
    const outcomeText =
      state.simulateOutcome === 'ERROR_4XX' ? 'Mock PG · 4xx 시뮬레이션'
        : (state.simulateOutcome === 'ERROR_5XX' ? 'Mock PG · 5xx 시뮬레이션' : 'Mock PG · 2xx');
    els.envStatusDot.classList.add(state.simulateOutcome === 'SUCCESS' ? 'dot-mock' : 'dot-sandbox');
    els.envStatusSummary.textContent = outcomeText;
    if (els.paramsAuthSummaryText) {
      els.paramsAuthSummaryText.textContent = `현재 ${outcomeText} 모드로 실행됩니다.`;
    }
    return;
  }

  const envMode = pg ? state.envPerPg[pg.id] : 'SANDBOX';
  if (envMode === 'LIVE' || envMode === 'SINGLE') {
    els.envStatusDot.classList.add('dot-live');
  } else {
    els.envStatusDot.classList.add('dot-sandbox');
  }

  const envLabel = envMode === 'SINGLE' ? `${pg ? pg.name : 'PG'} LIVE` : `${envMode} · 실제 PG`;
  els.envStatusSummary.textContent = envLabel;
  if (els.paramsAuthSummaryText && pg) {
    els.paramsAuthSummaryText.textContent = `실제 PG 호출 모드 (${computeDisplayTargetUrl(pg)})`;
  }
}

function renderDrawerContents() {
  const pg = drawerPg();
  if (!pg) return;

  els.modeMockBtn.classList.toggle('active', state.targetMode === 'MOCK');
  els.modeLiveBtn.classList.toggle('active', state.targetMode === 'LIVE');
  els.toggleSecretBtn.textContent = state.showSecrets ? '인증키 숨김' : '인증키 표시';

  const envMode = state.envPerPg[pg.id];
  let envHtml = '';

  if (state.targetMode === 'MOCK') {
    envHtml = `
      <div class="field-group">
        <label class="field-label" for="simulate-outcome-select">Mock PG 응답 시뮬레이션</label>
        <select id="simulate-outcome-select" class="field-select">
          <option value="SUCCESS" ${state.simulateOutcome === 'SUCCESS' ? 'selected' : ''}>정상 승인/조회 응답 (2xx)</option>
          <option value="ERROR_4XX" ${state.simulateOutcome === 'ERROR_4XX' ? 'selected' : ''}>PG 비즈니스 오류 (4xx · ExternalApiException)</option>
          <option value="ERROR_5XX" ${state.simulateOutcome === 'ERROR_5XX' ? 'selected' : ''}>PG 서버 오류 (5xx · 미확정 대사)</option>
        </select>
      </div>
      <p class="drawer-note">
        내장 Mock PG 모드에서는 실제 PG 계정 없이도 직렬화·인증 헤더 조립·마스킹 로그·예외 변환 전 과정을 검증할 수 있습니다.
      </p>
    `;
  } else if (pg.separateEnvironmentUrls) {
    envHtml = `
      <div class="field-group">
        <label class="field-label" for="endpoint-env-select">${escapeHtml(pg.name)} 엔드포인트 환경</label>
        <select id="endpoint-env-select" class="field-select">
          <option value="SANDBOX" ${envMode === 'SANDBOX' ? 'selected' : ''}>SANDBOX (테스트) — ${escapeHtml(pg.defaultSandboxBaseUrl)}</option>
          <option value="LIVE" ${envMode === 'LIVE' ? 'selected' : ''}>LIVE (운영) — ${escapeHtml(pg.defaultLiveBaseUrl)}</option>
          <option value="CUSTOM" ${envMode === 'CUSTOM' ? 'selected' : ''}>직접 입력 (Custom HTTPS Base URL)</option>
        </select>
      </div>
    `;
    if (pg.id === 'checkoutcom' && envMode !== 'CUSTOM') {
      envHtml += `
        <div class="field-group">
          <label class="field-label" for="cko-subdomain-input">Checkout.com 서브도메인 Prefix (선택)</label>
          <input id="cko-subdomain-input" type="text" class="field-input" value="${escapeHtml(state.subdomainPerPg[pg.id])}" placeholder="예: merchant01 (공백 시 기본 도메인)" />
        </div>
      `;
    }
    if (pg.id === 'naverpay' && envMode !== 'CUSTOM') {
      envHtml += `
        <div class="field-group">
          <label class="field-label" for="cko-subdomain-input">네이버페이 파트너 ID (선택)</label>
          <input id="cko-subdomain-input" type="text" class="field-input" value="${escapeHtml(state.subdomainPerPg[pg.id])}" placeholder="예: partner_id_01 (공백 시 기본 경로)" />
        </div>
      `;
    }
    if (envMode === 'CUSTOM') {
      envHtml += `
        <div class="field-group">
          <label class="field-label" for="live-baseurl-input">직접 입력 HTTPS Base URL</label>
          <input id="live-baseurl-input" type="url" class="field-input" value="${escapeHtml(state.customBaseUrlPerPg[pg.id])}" placeholder="https://..." />
        </div>
      `;
    } else {
      envHtml += `
        <div class="field-group">
          <label class="field-label" for="resolved-baseurl-preview">활성 엔드포인트 URL</label>
          <input id="resolved-baseurl-preview" type="text" readonly class="field-input readonly-url" value="${escapeHtml(computeDisplayTargetUrl(pg))}" />
        </div>
      `;
    }
  } else {
    envHtml = `
      <div class="field-group">
        <label class="field-label" for="endpoint-env-select">${escapeHtml(pg.name)} 엔드포인트 구성</label>
        <select id="endpoint-env-select" class="field-select">
          <option value="SINGLE" ${envMode !== 'CUSTOM' ? 'selected' : ''}>공식 단일 URL (${escapeHtml(pg.defaultLiveBaseUrl)})</option>
          <option value="CUSTOM" ${envMode === 'CUSTOM' ? 'selected' : ''}>직접 입력 (Custom HTTPS Base URL)</option>
        </select>
      </div>
    `;
    if (envMode === 'CUSTOM') {
      envHtml += `
        <div class="field-group">
          <label class="field-label" for="live-baseurl-input">직접 입력 HTTPS Base URL</label>
          <input id="live-baseurl-input" type="url" class="field-input" value="${escapeHtml(state.customBaseUrlPerPg[pg.id])}" placeholder="https://..." />
        </div>
      `;
    }
  }
  els.drawerEnvFieldsContainer.innerHTML = envHtml;

  const auth = state.authPerPg[pg.id];
  const secretType = state.showSecrets ? 'text' : 'password';
  let authHtml = '';

  if (pg.authType === 'BASIC_SECRET_ONLY') {
    authHtml = `
      <div class="field-group">
        <label class="field-label" for="auth-username-input">BasicAuth Secret Key</label>
        <input id="auth-username-input" type="${secretType}" class="field-input" value="${escapeHtml(auth.username)}" placeholder="${escapeHtml(pg.authHint)}" />
      </div>
    `;
  } else if (pg.authType === 'BASIC_USER_PASS') {
    authHtml = `
      <div class="field-group">
        <label class="field-label" for="auth-username-input">BasicAuth Username</label>
        <input id="auth-username-input" type="text" class="field-input" value="${escapeHtml(auth.username)}" />
      </div>
      <div class="field-group">
        <label class="field-label" for="auth-password-input">BasicAuth Password</label>
        <input id="auth-password-input" type="${secretType}" class="field-input" value="${escapeHtml(auth.password)}" />
      </div>
    `;
  } else if (pg.authType === 'NAVER_HEADERS') {
    authHtml = `
      <div class="field-group">
        <label class="field-label" for="auth-username-input">X-Naver-Client-Id</label>
        <input id="auth-username-input" type="text" class="field-input" value="${escapeHtml(auth.username)}" />
      </div>
      <div class="field-group">
        <label class="field-label" for="auth-password-input">X-Naver-Client-Secret</label>
        <input id="auth-password-input" type="${secretType}" class="field-input" value="${escapeHtml(auth.password)}" />
      </div>
      <div class="field-group">
        <label class="field-label" for="auth-extra-header-input">${escapeHtml(pg.extraAuthHeaderName || 'X-NaverPay-Chain-Id')} (선택)</label>
        <input id="auth-extra-header-input" type="text" class="field-input" value="${escapeHtml(auth.extraHeaderValue)}" placeholder="${escapeHtml(pg.extraAuthHeaderPlaceholder || '')}" />
      </div>
    `;
  } else if (pg.authType === 'PAYPAL_HYBRID') {
    authHtml = `
      <div class="field-group">
        <label class="field-label" for="auth-username-input">PayPal Client ID (OAuth2 토큰 발급용)</label>
        <input id="auth-username-input" type="text" class="field-input" value="${escapeHtml(auth.username)}" />
      </div>
      <div class="field-group">
        <label class="field-label" for="auth-password-input">PayPal Client Secret (OAuth2 토큰 발급용)</label>
        <input id="auth-password-input" type="${secretType}" class="field-input" value="${escapeHtml(auth.password)}" />
      </div>
      <div class="field-group">
        <label class="field-label" for="auth-bearer-input">OAuth2 Bearer Access Token (Orders · Payments · Vault용)</label>
        <input id="auth-bearer-input" type="${secretType}" class="field-input" value="${escapeHtml(auth.bearerToken)}" />
      </div>
      <div class="field-group">
        <label class="field-label" for="auth-extra-header-input">${escapeHtml(pg.extraAuthHeaderName || 'PayPal-Partner-Attribution-Id')} (선택)</label>
        <input id="auth-extra-header-input" type="text" class="field-input" value="${escapeHtml(auth.extraHeaderValue)}" placeholder="${escapeHtml(pg.extraAuthHeaderPlaceholder || '')}" />
      </div>
    `;
  } else if (pg.authType === 'BEARER' || pg.authType === 'BEARER_WITH_CONNECT') {
    authHtml = `
      <div class="field-group">
        <label class="field-label" for="auth-bearer-input">BearerAuth Secret Key / Token</label>
        <input id="auth-bearer-input" type="${secretType}" class="field-input" value="${escapeHtml(auth.bearerToken)}" />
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
  els.drawerAuthFieldsContainer.innerHTML = authHtml;

  const simSelect = document.getElementById('simulate-outcome-select');
  if (simSelect) {
    simSelect.addEventListener('change', (e) => {
      state.simulateOutcome = e.target.value;
      updateEnvStatusBadge();
    });
  }

  const envSelect = document.getElementById('endpoint-env-select');
  if (envSelect) {
    envSelect.addEventListener('change', (e) => {
      state.envPerPg[pg.id] = e.target.value;
      renderDrawerContents();
      updateEnvStatusBadge();
      if (currentPg()?.id === pg.id) {
        syncExistingWorldpayHateoasInputs(pg);
      }
    });
  }

  const subdomainInput = document.getElementById('cko-subdomain-input');
  if (subdomainInput) {
    subdomainInput.addEventListener('input', (e) => {
      state.subdomainPerPg[pg.id] = e.target.value;
      const previewEl = document.getElementById('resolved-baseurl-preview');
      if (previewEl) previewEl.value = computeDisplayTargetUrl(pg);
      updateEnvStatusBadge();
    });
  }

  const baseUrlInput = document.getElementById('live-baseurl-input');
  if (baseUrlInput) {
    baseUrlInput.addEventListener('input', (e) => {
      state.customBaseUrlPerPg[pg.id] = e.target.value;
      updateEnvStatusBadge();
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
}

/* ==========================================================================
   API Execution & Inspector Rendering
   ========================================================================== */
async function executeCurrentApi() {
  const pg = currentPg();
  const api = currentApi();
  if (!pg || !api || state.activeView !== 'WORKSPACE') return;

  if (api.hasRequestBody) {
    const raw = els.requestJsonEditor.value.trim();
    if (!(raw === '' && api.optionalRequestBody)) {
      if (isXmlEditorActive(pg)) {
        const check = parseBrowserXml(raw);
        if (!check.ok) {
          switchRequestTab('body');
          renderLocalSyntaxError('XML', check.error);
          return;
        }
      } else {
        try {
          JSON.parse(raw);
        } catch (err) {
          switchRequestTab('body');
          renderLocalSyntaxError('JSON', err.message);
          return;
        }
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
  els.sendRequestBtnLabel.textContent = '실행 중...';

  try {
    const res = await fetch('/api/playground/execute', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload)
    });
    const contentType = res.headers.get('content-type') || '';
    if (!contentType.includes('application/json')) {
      const rawErr = await res.text();
      els.responseStatusPill.className = 'status-pill status-TRANSPORT_ERROR';
      els.responseStatusPill.textContent = `HTTP ${res.status}`;
      els.responseJsonViewer.textContent = rawErr || `HTTP ${res.status} 응답을 수신했습니다.`;
      switchInspectorTab('response');
      return;
    }
    const result = await res.json();
    state.lastResult = result;
    recordHistory(pg, api, payload, result);
    renderExecutionResult(pg, api, result);
  } catch (networkErr) {
    els.responseStatusPill.className = 'status-pill status-TRANSPORT_ERROR';
    els.responseStatusPill.textContent = '네트워크 오류';
    els.responseJsonViewer.textContent = String(networkErr);
    switchInspectorTab('response');
  } finally {
    els.sendRequestBtn.disabled = false;
    els.sendRequestBtnLabel.textContent = 'API 실행';
  }
}

function renderLocalSyntaxError(kind, errMessage) {
  els.responseStatusPill.className = 'status-pill status-VALIDATION_ERROR';
  els.responseStatusPill.textContent = `${kind} 문법 오류`;
  els.responseJavaTypeChip.textContent = `Client ${kind} Parse`;
  els.responseLatencyChip.textContent = '0 ms';
  const msg = `요청 본문 ${kind} 에디터에 문법 오류가 있습니다. 수정 후 다시 실행해 주세요.\n\n${errMessage}`;
  if (kind === 'XML') {
    els.responseXmlViewer.textContent = msg;
    switchInspectorTab('xml');
  } else {
    els.responseJsonViewer.textContent = msg;
    switchInspectorTab('response');
  }
}

function renderExecutionResult(pg, api, result) {
  els.responseStatusPill.className = `status-pill status-${result.outcomeType}`;
  const labelMap = {
    SUCCESS: `${result.statusCode} OK · SDK 성공`,
    PG_API_ERROR: `${result.statusCode} · ${result.javaReturnOrExceptionType}`,
    TRANSPORT_ERROR: `전송 장애 · ${result.javaReturnOrExceptionType}`,
    VALIDATION_ERROR: `Fail-Fast 차단 · ${result.javaReturnOrExceptionType}`
  };
  els.responseStatusPill.textContent = labelMap[result.outcomeType] || result.outcomeType;
  els.responseJavaTypeChip.textContent = result.javaReturnOrExceptionType || '-';
  const targetDetail = result.targetMode === 'LIVE'
    ? `${result.resolvedEnvironment || 'LIVE'} · ${result.effectiveBaseUrl || ''}`
    : result.targetMode;
  els.responseLatencyChip.textContent = `${result.durationMs} ms · ${targetDetail}`;

  const issuedToken = api && api.id === 'paypal.issueToken' && result.outcomeType === 'SUCCESS'
    ? (result.responseJson?.access_token || result.responseJson?.accessToken || null)
    : null;
  state.lastIssuedPayPalToken = issuedToken;
  if (issuedToken) {
    els.applyPaypalTokenBtn.textContent = 'Bearer 토큰에 적용';
    els.paypalTokenBanner.classList.remove('hidden');
  } else {
    els.paypalTokenBanner.classList.add('hidden');
  }

  const hasXml = Boolean(result.rawResponseXml) || isWpgPg(pg);
  els.tabBtnXml.classList.toggle('hidden', !hasXml);
  if (result.rawResponseXml) {
    els.responseXmlViewer.innerHTML = highlightXml(result.rawResponseXml);
  } else if (isWpgPg(pg)) {
    els.responseXmlViewer.textContent =
      `<!-- HTTP 응답 수신 이전에 Fail-Fast 검증(${result.javaReturnOrExceptionType})에서 차단되었습니다. [응답 DTO] 탭에서 상세 사유를 확인하세요. -->`;
  }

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
        ? '// 실제 외부 PG(LIVE) 모드에서는 [SDK 마스킹 로그] 탭에서 요청·응답 로그를 확인하세요.'
        : '// 캡처된 와이어 페이로드가 없습니다.';
  }

  els.dtoToStringValue.innerHTML = highlightLogMasks(result.dtoToString || '-');

  if (isWpgPg(pg) && result.rawResponseXml && (state.activeInspectorTab === 'response' || state.activeInspectorTab === 'xml')) {
    switchInspectorTab('xml');
  } else if (isWpgPg(pg) && !result.rawResponseXml && state.activeInspectorTab === 'xml') {
    switchInspectorTab('response');
  }
}

function recordHistory(pg, api, requestPayload, result) {
  state.history.unshift({
    timestamp: new Date().toLocaleTimeString('ko-KR', { hour12: false }),
    pgId: pg.id,
    pgName: pg.name,
    apiId: api.id,
    httpMethod: api.httpMethod,
    apiTitle: api.title,
    wpgFormat: isWpgPg(pg) ? state.wpgEditorFormat : null,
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
      if (entry.wpgFormat) {
        state.wpgEditorFormat = entry.wpgFormat;
      }
      openWorkspaceView(entry.pgId, entry.apiId, true);
      if (entry.requestPayload.requestJson != null) {
        els.requestJsonEditor.value = entry.requestPayload.requestJson;
        updateEditorLineNumbersAndValidate();
      }
      state.lastResult = entry.result;
      renderExecutionResult(currentPg(), currentApi(), entry.result);
    });
    els.historyListContainer.appendChild(btn);
  });
}

function switchInspectorTab(tabName) {
  state.activeInspectorTab = tabName;
  document.querySelectorAll('.inspector-tab-btn').forEach((btn) => {
    btn.classList.toggle('active', btn.dataset.tab === tabName);
  });
  ['xml', 'response', 'logs', 'wire', 'history'].forEach((panel) => {
    const el = document.getElementById(`inspector-panel-${panel}`);
    if (el) {
      el.classList.toggle('hidden', panel !== tabName);
    }
  });
}

function setWpgEditorFormat(fmt) {
  if (state.wpgEditorFormat === fmt) return;
  state.wpgEditorFormat = fmt;
  const pg = currentPg();
  const api = currentApi();
  if (pg) syncProtocolTabsForPg(pg);
  if (api) renderPresetsAndEditor(api);
}

/* ==========================================================================
   Event Wiring
   ========================================================================== */
window.addEventListener('hashchange', syncRouteFromHash);

els.backToHubBtn.addEventListener('click', () => openHubView(true));

els.pgQuickSelect.addEventListener('change', (e) => {
  openWorkspaceView(e.target.value, null, true);
});

els.wpgFmtXmlBtn.addEventListener('click', () => setWpgEditorFormat('XML'));
els.wpgFmtJsonBtn.addEventListener('click', () => setWpgEditorFormat('JSON'));

// Hub filters & search
document.querySelectorAll('.filter-pill-btn').forEach((btn) => {
  btn.addEventListener('click', () => {
    state.hubFilter = btn.dataset.filter;
    document.querySelectorAll('.filter-pill-btn').forEach((b) => {
      b.classList.toggle('active', b === btn);
    });
    renderHubCards();
  });
});

els.hubSearchInput.addEventListener('input', (e) => {
  state.hubSearch = e.target.value;
  renderHubCards();
});

// Workspace sidebar search & request tabs
els.apiFilterInput.addEventListener('input', renderApiSidebar);

document.querySelectorAll('[data-req-tab]').forEach((btn) => {
  btn.addEventListener('click', () => switchRequestTab(btn.dataset.reqTab));
});

els.jumpToParamsTabBtn.addEventListener('click', () => switchRequestTab('params'));
els.bodylessOpenParamsBtn.addEventListener('click', () => switchRequestTab('params'));

// Drawer triggers
els.openEnvDrawerBtn.addEventListener('click', openEnvDrawer);
els.openDrawerFromParamsBtn.addEventListener('click', openEnvDrawer);
els.closeEnvDrawerBtn.addEventListener('click', closeEnvDrawer);
els.doneEnvDrawerBtn.addEventListener('click', closeEnvDrawer);
els.drawerBackdrop.addEventListener('click', closeEnvDrawer);

els.modeMockBtn.addEventListener('click', () => {
  state.targetMode = 'MOCK';
  renderDrawerContents();
  updateEnvStatusBadge();
});

els.modeLiveBtn.addEventListener('click', () => {
  state.targetMode = 'LIVE';
  renderDrawerContents();
  updateEnvStatusBadge();
  const pg = currentPg();
  if (pg) syncExistingWorldpayHateoasInputs(pg);
});

els.drawerPgSelect.addEventListener('change', (e) => {
  state.drawerPgId = e.target.value;
  renderDrawerContents();
});

els.toggleSecretBtn.addEventListener('click', () => {
  state.showSecrets = !state.showSecrets;
  renderDrawerContents();
});

els.resetPgAuthBtn.addEventListener('click', () => {
  const pg = drawerPg();
  if (!pg) return;
  state.authPerPg[pg.id] = buildDefaultAuthForPg(pg);
  renderDrawerContents();
});

// PayPal 1-click token apply
els.applyPaypalTokenBtn.addEventListener('click', () => {
  if (!state.lastIssuedPayPalToken || !state.authPerPg.paypal) return;
  state.authPerPg.paypal.bearerToken = state.lastIssuedPayPalToken;
  els.applyPaypalTokenBtn.textContent = '적용 완료 ✓';
  if (state.drawerOpen && state.drawerPgId === 'paypal') {
    renderDrawerContents();
  }
});

// Editor interactions & shortcuts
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
  if (e.key === 'Escape' && state.drawerOpen) {
    closeEnvDrawer();
    return;
  }
  if ((e.ctrlKey || e.metaKey) && e.key === 'Enter' && state.activeView === 'WORKSPACE' && !state.drawerOpen) {
    e.preventDefault();
    executeCurrentApi();
  }
});

els.formatJsonBtn.addEventListener('click', () => {
  const raw = els.requestJsonEditor.value.trim();
  if (!raw) return;
  if (isXmlEditorActive()) {
    els.requestJsonEditor.value = formatXmlString(raw);
    updateEditorLineNumbersAndValidate();
    return;
  }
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
  let text = '';
  if (state.lastResult) {
    text = (state.activeInspectorTab === 'xml' && state.lastResult.rawResponseXml)
      ? state.lastResult.rawResponseXml
      : JSON.stringify(state.lastResult.responseJson, null, 2);
  }
  await navigator.clipboard.writeText(text);
  els.copyResponseBtn.textContent = '복사됨';
  setTimeout(() => { els.copyResponseBtn.textContent = '응답 복사'; }, 1200);
});

els.sendRequestBtn.addEventListener('click', executeCurrentApi);

document.querySelectorAll('.inspector-tab-btn').forEach((btn) => {
  btn.addEventListener('click', () => switchInspectorTab(btn.dataset.tab));
});

initCatalog();
