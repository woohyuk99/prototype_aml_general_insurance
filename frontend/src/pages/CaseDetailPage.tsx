import { useQuery } from '@tanstack/react-query';
import { Link, useParams } from 'react-router';
import { api } from '../api/endpoints';
import type { CaseDetail, Txn } from '../api/types';
import { CaseActions } from '../components/CaseActions';
import { Loaded } from '../components/ui';
import { dateTime, dueLabel, won } from '../lib/format';
import { isPayout, RELATION, STATUS, TXN_TYPE } from '../lib/labels';

export function CaseDetailPage() {
  const id = Number(useParams().id);
  const query = useQuery({ queryKey: ['case', id], queryFn: () => api.case(id) });
  return (
    <div className="wrap page">
      <p><Link to="/cases">의심거래 목록</Link></p>
      <Loaded query={query}>{(c) => <Detail c={c} />}</Loaded>
    </div>
  );
}

function Detail({ c }: { c: CaseDetail }) {
  const s = c.summary;
  const max = Math.max(...c.transactions.map((t) => t.amount), 1);
  return (
    <>
      <div className="between">
        <h1>{s.title}</h1>
        <strong className={s.reportDueOn ? 'hot' : ''}>{STATUS[s.status]}{s.reportDueOn && `, ${dueLabel(s.reportDueOn)}`}</strong>
      </div>
      <p className="muted">
        <Link to={`/customers/${c.customerId}`}>{s.customerName}</Link>, 금액 {won(s.amount)}, 위험점수 {s.score}
        {c.assignee && `, 담당 ${c.assignee}`}
      </p>
      <p className="reason">{c.reason}</p>

      <h2>누가 내고 누가 받는가</h2>
      <div className="flow">
        <Party title="돈 낸 사람" txns={c.transactions.filter((t) => t.type === 'PREMIUM')} />
        <Party title="돈 받는 사람" txns={c.transactions.filter((t) => isPayout(t.type))} />
      </div>

      {c.transactions.length > 0 && (
        <>
          <h2>거래 흐름</h2>
          <ul className="events">
            {c.transactions.map((t) => (
              <li key={t.id}>
                <span>{t.tradeOn}</span>
                <span>{TXN_TYPE[t.type]}, {t.counterparty}{t.cash && ', 현금'}</span>
                <span className={isPayout(t.type) ? 'out' : ''}>
                  {t.amount > 0 && <><i style={{ width: `${Math.max((t.amount / max) * 100, 2)}%` }} />{isPayout(t.type) ? '나감' : '들어옴'} {won(t.amount)}</>}
                </span>
              </li>
            ))}
          </ul>
        </>
      )}

      {/* key를 주면 다른 건으로 넘어갈 때 쓰던 의견이 섞이지 않는다. */}
      <CaseActions key={s.id} c={c} />

      <h2>처리 이력</h2>
      <ul className="history">
        {c.history.map((h, i) => (
          <li key={i}><span className="muted">{dateTime(h.at)}</span> {h.actor}, {h.action}{h.detail && <><br /><span className="muted">{h.detail}</span></>}</li>
        ))}
      </ul>
    </>
  );
}

function Party({ title, txns }: { title: string; txns: Txn[] }) {
  const names = [...new Set(txns.map((t) => t.counterparty))];
  const relations = [...new Set(txns.map((t) => RELATION[t.relation]))];
  const suspicious = txns.some((t) => t.relation === 'UNVERIFIED');
  return (
    <div className={suspicious ? 'party bad' : 'party'}>
      <small>{title}</small>
      <b>{names.length === 0 ? '관련 거래 없음' : names.length === 1 ? names[0] : `${names[0]} 외 ${names.length - 1}명`}</b>
      {txns.length > 0 && <span>{relations.join(', ')}, {won(txns.reduce((sum, t) => sum + t.amount, 0))}</span>}
    </div>
  );
}
