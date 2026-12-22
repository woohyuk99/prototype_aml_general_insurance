// 백엔드 없이 화면을 볼 때 쓰는 가짜 서버. 데이터는 메모리에만 있고 끄면 사라진다.
// 탐지는 R01, R02, R08만 흉내 낸다. 정확한 규칙은 백엔드 core 모듈에 있다.
import { createServer } from 'node:http';

const iso = (d) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
const ago = (n) => { const d = new Date(); d.setDate(d.getDate() - n); return iso(d); };
const parse = (s) => { const [y, m, d] = s.split('-').map(Number); return new Date(y, m - 1, d); };
const plus = (s, n) => { const d = parse(s); d.setDate(d.getDate() + n); return iso(d); };
const gap = (a, b) => Math.round((Date.parse(b) - Date.parse(a)) / 864e5);
const won = (n) => `${Math.round(n / 1e4).toLocaleString('ko-KR')}만원`;
const fail = (status, detail) => { throw { status, detail }; };

const PW = 'local-test-password';
const users = [['admin', '관리자', 'ADMIN'], ['staff', '한지우', 'STAFF'], ['head', '오세린', 'HEAD']]
  .map(([username, displayName, role], i) => ({ id: i + 1, username, password: PW, displayName, role, enabled: true }));
const customers = [], contracts = [], txns = [], cases = [], reports = [], watch = [];
let holidays = [{ holidayOn: '2026-12-25', name: '성탄절' }, { holidayOn: '2027-01-01', name: '신정' }];
let weights = { customerType: 30, country: 25, product: 30, channel: 15 };
const PRODUCT = { LONG_TERM_SAVINGS: 85, LONG_TERM_PROPERTY: 60, LONG_TERM_PROTECTION: 45, CARGO: 80, SURETY: 45, FIRE: 35, ACCIDENT: 20, AUTO: 15 };
const RULES = {
  R01: ['고액 납입 후 단기 해지', 'REFUND', 60, '일 이내', ['납입 자금의 출처 확인', '해지 사유와 손실 감수 이유 확인', '환급 계좌 예금주와 계약자 관계 확인']],
  R02: ['제3자 보험료 대납', 'PREMIUM', 3000, '만원 이상', ['대납자와 계약자 관계 확인', '계약자 소득 대비 보험료 수준 확인', '대납자의 다른 계약 대납 이력 조회']],
  R03: ['계약자 변경 직후 해지·청구', 'CHANGE', 28, '일 이내', []], R04: ['과오납 후 다른 계좌 환급', 'REFUND', 1000, '만원 이상', []],
  R05: ['동일 업체 반복 청구', 'CLAIM', 6, '건 이상', []], R06: ['현금 분할 납입', 'PREMIUM', 2000, '만원 이상', []],
  R07: ['해상·적하 고위험 항로', 'UNDERWRITING', 70, '점 이상', []],
  R08: ['보험금 제3자 계좌 지급', 'CLAIM', 2000, '만원 이상', ['수익자 본인 의사 확인', '수취인과 수익자 관계 확인', '지급 요청 채널과 접속 정보 확인']],
  R09: ['요주의 명단 일치', 'UNDERWRITING', 0, '', []],
};
const rules = Object.entries(RULES).map(([rule, [title, , threshold, unit]]) => ({ rule, title, threshold, unit, enabled: true }));
const OPEN = ['NEW', 'INVESTIGATING', 'WAITING_APPROVAL', 'REPORT_DECIDED'];
const STAGES = { UNDERWRITING: '청약', PREMIUM: '납입', CHANGE: '변경', CLAIM: '보험금', REFUND: '해지·환급' };

const byId = (list, id, what) => list.find((x) => x.id === Number(id)) ?? fail(404, `${what}을(를) 찾을 수 없습니다.`);
const timing = (c) => (!c.maturityRefund && !c.surrenderRefund ? 'EXEMPT' : c.form === 'SELF' ? 'BEFORE_CONTRACT' : 'AT_PAYOUT');
const TIMING = { EXEMPT: '고객확인 면제 대상', BEFORE_CONTRACT: '계약 체결 전에 고객확인', AT_PAYOUT: '지급할 때 수익자 확인' };
const page = (list, q, map = (x) => x) => {
  const p = Number(q.get('page') ?? 0), size = Number(q.get('size') ?? 50);
  return { items: list.slice(p * size, (p + 1) * size).map(map), page: p, size, total: list.length };
};
const score = (u) => {
  const product = Math.max(20, ...contracts.filter((c) => c.customerId === u.id).map((c) => PRODUCT[c.product]));
  const w = weights;
  return Math.round((u.typeScore * w.customerType + u.countryScore * w.country + product * w.product + u.channelScore * w.channel)
    / (w.customerType + w.country + w.product + w.channel));
};
function customerView(u) {
  const s = score(u), grade = s >= 70 ? 'HIGH' : s >= 40 ? 'MEDIUM' : 'LOW', own = contracts.filter((c) => c.customerId === u.id);
  let next = null;
  if (u.lastCddOn) { const d = parse(u.lastCddOn); d.setFullYear(d.getFullYear() + { HIGH: 1, MEDIUM: 2, LOW: 3 }[grade]); next = iso(d); }
  const required = own.length === 0 || own.some((c) => timing(c) !== 'EXEMPT');
  return { id: u.id, name: u.name, type: u.type, riskScore: s, riskGrade: grade, lastCddOn: u.lastCddOn, lastCddBy: u.lastCddBy, nextCddOn: next,
    cddRequired: required, cddOverdue: required && (!next || next < ago(0)),
    requiredItems: ['실명확인증표와 이름 대조', '주소와 연락처 확인', ...(u.type === 'CORPORATION' ? ['실제소유자 확인'] : []), ...(grade === 'HIGH' ? ['거래 목적 확인', '자금 출처 확인'] : [])] };
}
const contractView = (c) => ({ id: c.id, policyNo: c.policyNo, customerId: c.customerId, product: c.product, startOn: c.startOn, beneficiary: c.beneficiary, cddTiming: timing(c) });
function dueOn(from) {
  let d = from;
  for (let n = 3; n > 0;) { d = plus(d, 1); if (parse(d).getDay() % 6 && !holidays.some((h) => h.holidayOn === d)) n--; }
  return d;
}
const summary = (c) => ({ id: c.id, rule: c.rule, title: RULES[c.rule][0], stage: RULES[c.rule][1], status: c.status, customerName: byId(customers, c.customerId, '고객').name,
  amount: c.amount, score: c.score, tradeOn: c.tradeOn, reportDueOn: c.status === 'REPORT_DECIDED' ? dueOn(c.decidedOn) : null, version: c.version });
const detail = (c) => ({ summary: summary(c), customerId: c.customerId, contractId: c.contractId, reason: c.reason,
  transactions: txns.filter((t) => c.txnIds.includes(t.id)).sort((a, b) => (a.tradeOn < b.tradeOn ? -1 : 1)),
  checks: RULES[c.rule][4].map((label, no) => ({ no, label, checked: c.checks.includes(no) })), opinion: c.opinion, assignee: c.assignee, proposal: c.proposal,
  requestedBy: c.requestedBy, decidedBy: c.decidedBy, decidedOn: c.decidedOn, reportedOn: c.reportedOn, fiuReceiptNo: c.fiuReceiptNo, history: c.history });
const log = (c, actor, action, text = null) => c.history.push({ at: new Date().toISOString(), actor, action, detail: text });

function detect() {
  const created = [];
  const on = (r) => rules.find((x) => x.rule === r).enabled, th = (r) => rules.find((x) => x.rule === r).threshold;
  const hit = (rule, key, contract, list, amount, reason) => {
    if (cases.some((c) => c.rule === rule && c.key === key)) return;
    const c = { id: cases.length + 1, rule, key, customerId: contract.customerId, contractId: contract.id, status: 'NEW', amount, reason, tradeOn: list.at(-1).tradeOn,
      score: Math.min(99, Math.round(35 + Math.min(25, amount / 1.5e7) + (list.some((t) => t.relation === 'UNVERIFIED') ? 20 : 0) + score(byId(customers, contract.customerId, '고객')) * 0.2)),
      txnIds: list.map((t) => t.id), checks: [], opinion: null, assignee: null, proposal: null, requestedBy: null, decidedBy: null, decidedOn: null, reportedOn: null, fiuReceiptNo: null, version: 0, history: [] };
    log(c, 'system', '탐지', reason);
    cases.push(c);
    created.push(c.id);
  };
  for (const c of contracts) {
    const own = txns.filter((t) => t.contractId === c.id).sort((a, b) => (a.tradeOn < b.tradeOn ? -1 : 1));
    const paid = own.filter((t) => t.type === 'PREMIUM');
    for (const t of own) {
      const p = paid.filter((x) => x.amount >= 5e7 && x.tradeOn <= t.tradeOn).at(-1);
      if (on('R01') && t.type === 'SURRENDER' && p && gap(p.tradeOn, t.tradeOn) <= th('R01'))
        hit('R01', 'T' + t.id, c, [p, t], p.amount, `${won(p.amount)}을 낸 지 ${gap(p.tradeOn, t.tradeOn)}일 만에 해지하고 ${won(t.amount)}을 ${t.counterparty} 계좌로 받는 거래입니다.`);
      if (on('R08') && t.type === 'CLAIM' && t.relation === 'UNVERIFIED' && t.amount >= th('R08') * 1e4)
        hit('R08', 'T' + t.id, c, [t], t.amount, `보험금 ${won(t.amount)}을 수익자와 관계가 확인되지 않은 ${t.counterparty} 계좌로 보내는 거래입니다.`);
    }
    const others = paid.filter((t) => t.relation === 'UNVERIFIED'), sum = others.reduce((a, t) => a + t.amount, 0);
    if (on('R02') && others.length && sum >= th('R02') * 1e4) hit('R02', 'C' + c.id, c, others, sum, `보험료 ${won(sum)}을 관계가 확인되지 않은 ${new Set(others.map((t) => t.counterparty)).size}명이 냈습니다.`);
  }
  return created;
}
function register(list) {
  const added = list.map((r, i) => {
    const err = (m) => fail(422, list.length > 1 ? `${i + 1}번째 거래: ${m}` : m);
    const c = contracts.find((x) => x.policyNo === r.policyNo) ?? err('증권번호가 없습니다.');
    if (r.tradeOn > ago(0)) err('거래일은 오늘 이후일 수 없습니다.');
    if (r.tradeOn < c.startOn) err('거래일이 계약일보다 빠릅니다.');
    if (['CLAIM', 'SURRENDER', 'REFUND'].includes(r.type) && timing(c) === 'AT_PAYOUT' && !r.beneficiaryVerified) err('타인을 위한 보험은 지급 전에 수익자 고객확인을 마쳐야 합니다.');
    return { contractId: c.id, type: r.type, tradeOn: r.tradeOn, amount: r.amount, counterparty: r.counterparty, relation: r.relation, cash: r.cash };
  }).map((t) => { const x = { id: txns.length + 1, ...t }; txns.push(x); return x.id; });
  return { txnIds: added, newCaseIds: detect() };
}
function change(id, body, user, action, from, work, text) {
  const c = byId(cases, id, '의심거래 건');
  if (c.version !== body.version) fail(409, '그사이 내용이 바뀌었습니다. 다시 조회한 뒤 처리하세요.');
  if (c.status !== from) fail(409, '지금 상태에서는 할 수 없는 처리입니다.');
  work(c);
  c.version++;
  log(c, user.username, action, text);
  return detail(c);
}
function ctr(q) {
  const m = new Map();
  for (const t of txns.filter((x) => x.cash && x.tradeOn >= q.get('from') && x.tradeOn <= q.get('to'))) {
    const customerId = contracts.find((c) => c.id === t.contractId).customerId, direction = t.type === 'PREMIUM' ? 'RECEIVED' : 'PAID', k = [customerId, t.tradeOn, direction].join();
    const g = m.get(k) ?? { customerId, customerName: byId(customers, customerId, '고객').name, tradeOn: t.tradeOn, direction, total: 0 };
    g.total += t.amount;
    m.set(k, g);
  }
  return [...m.values()].sort((a, b) => b.total - a.total).map((g) => {
    const same = reports.filter((r) => r.customerId === g.customerId && r.tradeOn === g.tradeOn && r.direction === g.direction), big = g.total >= 1e7;
    return { ...g, dueOn: big ? plus(g.tradeOn, 30) : null, state: !big ? 'NOT_REQUIRED' : same.some((r) => r.total === g.total) ? 'REPORTED' : same.length ? 'CHANGED_AFTER_REPORT' : 'PENDING' };
  });
}

const S = ['STAFF'], H = ['HEAD'], A = ['ADMIN'], SH = ['STAFF', 'HEAD'], ALL = ['STAFF', 'HEAD', 'ADMIN'];
const userView = ({ password, ...u }) => u;
const routes = [
  ['GET', '/me', ALL, ({ user }) => ({ username: user.username, displayName: user.displayName, role: user.role })],
  ['GET', '/cases/dashboard', SH, () => {
    const open = cases.filter((c) => OPEN.includes(c.status)), dues = cases.filter((c) => c.status === 'REPORT_DECIDED').map((c) => dueOn(c.decidedOn)).sort();
    return { stages: Object.entries(STAGES).map(([stage, label]) => { const l = open.filter((c) => RULES[c.rule][1] === stage); return { stage, label, count: l.length, amount: l.reduce((a, c) => a + c.amount, 0) }; }),
      nearestReportDueOn: dues[0] ?? null, dueCount: dues.filter((d) => d === dues[0]).length, overdueCount: dues.filter((d) => d < ago(0)).length };
  }],
  ['GET', '/cases', SH, ({ q }) => { const st = q.getAll('status'); return page(cases.filter((c) => (st.length ? st : OPEN).includes(c.status) && (!q.get('stage') || RULES[c.rule][1] === q.get('stage'))).sort((a, b) => b.score - a.score || a.id - b.id), q, summary); }],
  ['GET', '/cases/:id', SH, ({ id }) => detail(byId(cases, id, '의심거래 건'))],
  ['POST', '/cases/:id/start', S, ({ id, body, user }) => change(id, body, user, '조사 시작', 'NEW', (c) => { c.status = 'INVESTIGATING'; c.assignee = user.username; })],
  ['PUT', '/cases/:id/opinion', S, ({ id, body, user }) => change(id, body, user, '의견 저장', 'INVESTIGATING', (c) => { c.checks = body.checks; c.opinion = body.opinion; })],
  ['POST', '/cases/:id/submit', S, ({ id, body, user }) => change(id, body, user, body.proposal === 'REPORT' ? '보고 결재 요청' : '보고 제외 요청', 'INVESTIGATING', (c) => {
    if (c.checks.length < RULES[c.rule][4].length) fail(422, '확인 항목을 모두 마쳐야 합니다.');
    if ((c.opinion ?? '').trim().length < 10) fail(422, '조사 의견을 10자 이상 적어야 합니다.');
    c.status = 'WAITING_APPROVAL'; c.proposal = body.proposal; c.requestedBy = user.username; })],
  ['POST', '/cases/:id/approve', H, ({ id, body, user }) => change(id, body, user, '승인', 'WAITING_APPROVAL', (c) => { c.status = c.proposal === 'EXCLUDE' ? 'EXCLUDED' : 'REPORT_DECIDED'; c.decidedBy = user.username; c.decidedOn = ago(0); })],
  ['POST', '/cases/:id/reject', H, ({ id, body, user }) => change(id, body, user, '반려', 'WAITING_APPROVAL', (c) => { c.status = 'INVESTIGATING'; c.proposal = null; c.requestedBy = null; }, body.reason)],
  ['POST', '/cases/:id/reported', S, ({ id, body, user }) => change(id, body, user, 'FIU 보고 완료', 'REPORT_DECIDED', (c) => { c.status = 'REPORTED'; c.reportedOn = ago(0); c.fiuReceiptNo = body.fiuReceiptNo; }, `접수번호 ${body.fiuReceiptNo}`)],
  ['GET', '/customers', SH, ({ q }) => page(customers.filter((u) => u.name.includes(q.get('name') ?? '')), q, customerView)],
  ['POST', '/customers', S, ({ body }) => { const u = { id: customers.length + 1, lastCddOn: null, lastCddBy: null, ...body }; customers.push(u); return customerView(u); }],
  ['GET', '/customers/:id', SH, ({ id }) => customerView(byId(customers, id, '고객'))],
  ['POST', '/customers/:id/cdd', S, ({ id, body, user }) => { const u = byId(customers, id, '고객'), miss = customerView(u).requiredItems.filter((x) => !body.checkedItems.includes(x)); if (miss.length) fail(422, '확인하지 않은 항목이 있습니다: ' + miss.join(', ')); u.lastCddOn = ago(0); u.lastCddBy = user.username; return customerView(u); }],
  ['GET', '/contracts/cdd-judgement', SH, ({ q }) => { const t = timing({ maturityRefund: q.get('maturityRefund') === 'true', surrenderRefund: q.get('surrenderRefund') === 'true', form: q.get('form') }); return { timing: t, label: TIMING[t] }; }],
  ['GET', '/contracts', SH, ({ q }) => contracts.filter((c) => c.customerId === Number(q.get('customerId'))).map(contractView)],
  ['POST', '/contracts', S, ({ body }) => { const u = byId(customers, body.customerId, '고객'); if (timing(body) === 'BEFORE_CONTRACT' && !u.lastCddOn) fail(422, '계약자 고객확인을 마쳐야 계약을 등록할 수 있습니다.'); if (contracts.some((c) => c.policyNo === body.policyNo)) fail(409, '이미 등록된 증권번호입니다.'); const c = { id: contracts.length + 1, ...body }; contracts.push(c); return { contract: contractView(c), newCaseIds: detect() }; }],
  ['GET', '/transactions', SH, ({ q }) => page(txns.filter((t) => t.contractId === Number(q.get('contractId'))).sort((a, b) => (a.tradeOn < b.tradeOn ? 1 : -1)), q)],
  ['POST', '/transactions/bulk', S, ({ body }) => register(body.transactions)],
  ['GET', '/ctr', SH, ({ q }) => { if (gap(q.get('from'), q.get('to')) < 0 || gap(q.get('from'), q.get('to')) > 92) fail(422, '조회 기간은 92일까지입니다.'); return ctr(q); }],
  ['POST', '/ctr/reports', S, ({ body }) => { reports.push(body); return ctr(new URLSearchParams({ from: body.tradeOn, to: body.tradeOn })).find((x) => x.customerId === body.customerId && x.direction === body.direction); }],
  ['GET', '/settings/rules', ALL, () => rules], ['GET', '/settings/risk-weights', ALL, () => weights], ['GET', '/settings/holidays', ALL, () => holidays], ['GET', '/settings/watch-list', ALL, () => watch],
  ['PUT', '/settings/rules/:id', A, ({ id, body }) => Object.assign(rules.find((r) => r.rule === id) ?? fail(404, '탐지 기준을(를) 찾을 수 없습니다.'), body)],
  ['PUT', '/settings/risk-weights', A, ({ body }) => (weights = body)],
  ['PUT', '/settings/holidays', A, ({ body }) => { holidays = [...holidays.filter((h) => h.holidayOn !== body.holidayOn), body].sort((a, b) => (a.holidayOn < b.holidayOn ? -1 : 1)); }],
  ['DELETE', '/settings/holidays/:id', A, ({ id }) => { holidays = holidays.filter((h) => h.holidayOn !== id); }],
  ['POST', '/settings/watch-list', A, ({ body }) => { const w = { id: Date.now(), ...body }; watch.push(w); return w; }],
  ['DELETE', '/settings/watch-list/:id', A, ({ id }) => { watch.splice(watch.findIndex((w) => w.id === Number(id)), 1); }],
  ['POST', '/settings/rescan', A, () => ({ newCases: detect().length })],
  ['GET', '/users', A, () => users.map(userView)],
  ['POST', '/users', A, ({ body }) => { if (users.some((u) => u.username === body.username)) fail(409, '이미 있는 아이디입니다.'); const u = { id: users.length + 1, ...body, enabled: true }; users.push(u); return userView(u); }],
  ['POST', '/users/:id/disable', A, ({ id }) => userView(Object.assign(byId(users, id, '사용자'), { enabled: false }))],
].map(([method, path, roles, run]) => ({ method, re: new RegExp(`^/api${path.replace(':id', '([^/]+)')}$`), roles, run }));

// 가상의 예시 데이터
const seed = (name, type, scores, cdd, product, policyNo, days, list) => {
  const u = { id: customers.length + 1, name, type, typeScore: scores[0], countryScore: scores[1], channelScore: scores[2], lastCddOn: ago(cdd), lastCddBy: 'staff' };
  customers.push(u);
  const refund = product.startsWith('LONG_TERM');
  contracts.push({ id: contracts.length + 1, policyNo, customerId: u.id, product, startOn: ago(days), maturityRefund: refund, surrenderRefund: refund, form: 'SELF', beneficiary: name, routeScore: 0 });
  register(list.map(([t, d, amount, counterparty, relation, cash = false]) => ({ policyNo, type: t, tradeOn: ago(d), amount, counterparty, relation, cash })));
};
seed('윤○석', 'INDIVIDUAL', [60, 20, 65], 36, 'LONG_TERM_SAVINGS', 'L-1001', 36, [['PREMIUM', 36, 480e6, '윤○석', 'SELF'], ['SURRENDER', 1, 4624e5, '더○상사', 'UNVERIFIED']]);
seed('이○수', 'INDIVIDUAL', [20, 20, 65], 130, 'LONG_TERM_SAVINGS', 'L-1005', 60, [['PREMIUM', 20, 50e6, '장○우', 'UNVERIFIED'], ['PREMIUM', 13, 40e6, '손○미', 'UNVERIFIED'], ['PREMIUM', 4, 30e6, '(주)가○', 'UNVERIFIED']]);
seed('강○희', 'INDIVIDUAL', [20, 20, 65], 500, 'ACCIDENT', 'P-4001', 300, [['PREMIUM', 300, 12e5, '강○희', 'SELF'], ['CLAIM', 12, 35e6, '조○태', 'UNVERIFIED']]);
seed('미○건설', 'CORPORATION', [45, 20, 25], 800, 'SURETY', 'G-6001', 40, [['PREMIUM', 12, 22e6, '미○건설', 'SELF', true]]);
seed('배○훈', 'INDIVIDUAL', [20, 20, 25], 1200, 'LONG_TERM_PROTECTION', 'L-1011', 1190, [['PREMIUM', 5, 6e6, '배○훈', 'SELF', true], ['PREMIUM', 5, 75e5, '배○훈', 'SELF', true], ['PREMIUM', 3, 9e6, '배○훈', 'SELF', true]]);

createServer(async (req, res) => {
  const send = (status, body) => { res.writeHead(status, { 'Content-Type': 'application/json; charset=utf-8' }); res.end(body === undefined ? '' : JSON.stringify(body)); };
  try {
    const url = new URL(req.url, 'http://localhost');
    let text = '';
    for await (const chunk of req.setEncoding('utf8')) text += chunk;
    const [name, ...rest] = Buffer.from((req.headers.authorization ?? '').replace('Basic ', ''), 'base64').toString().split(':');
    const user = users.find((u) => u.enabled && u.username === name && u.password === rest.join(':'));
    if (!user) return send(401);
    const found = routes.map((r) => ({ r, m: r.method === req.method && url.pathname.match(r.re) })).find((x) => x.m);
    if (!found) return send(404, { detail: '없는 주소입니다.' });
    if (!found.r.roles.includes(user.role)) return send(403);
    const body = found.r.run({ id: found.m[1] && decodeURIComponent(found.m[1]), q: url.searchParams, body: text ? JSON.parse(text) : undefined, user });
    send(body === undefined ? 204 : 200, body);
  } catch (e) {
    if (e?.status) send(e.status, { detail: e.detail });
    else { console.error(e); send(500); }
  }
}).listen(8080, '127.0.0.1', () => console.log(`가짜 백엔드: http://localhost:8080  계정 staff, head, admin / 비밀번호 ${PW}`));
