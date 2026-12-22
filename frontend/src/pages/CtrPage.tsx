import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { api } from '../api/endpoints';
import type { CtrState, CtrView } from '../api/types';
import { useMe } from '../auth';
import { ErrorText, Field, Loaded, Page, useSave } from '../components/ui';
import { addDays, dueLabel, today, won } from '../lib/format';

const LIMIT = 10_000_000;
const STATE: Record<CtrState, string> = {
  NOT_REQUIRED: '대상 아님', PENDING: '보고 필요', REPORTED: '보고함', CHANGED_AFTER_REPORT: '보고 후 금액이 바뀜',
};

export function CtrPage() {
  const me = useMe();
  const [from, setFrom] = useState(addDays(today(), -30));
  const [to, setTo] = useState(today());
  const list = useQuery({
    queryKey: ['ctr', from, to], queryFn: () => api.ctr(from, to), enabled: !!from && !!to, placeholderData: keepPreviousData,
  });
  const report = useSave((r: CtrView) => api.markCtrReported(r));
  return (
    <Page title="고액현금거래" lead="한 사람이 하루 동안 낸 현금과 받은 현금을 각각 더해 1천만원 이상이면 30일 안에 FIU에 보고합니다. 막대의 세로선이 1천만원입니다.">
      <div className="filters">
        <Field label="시작일" type="date" value={from} onChange={(e) => setFrom(e.target.value)} />
        <Field label="종료일" type="date" value={to} onChange={(e) => setTo(e.target.value)} />
      </div>
      <ErrorText error={report.error} />
      <Loaded query={list}>
        {(rows) => {
          if (rows.length === 0) return <p className="empty">이 기간에 현금 거래가 없습니다.</p>;
          const max = Math.max(LIMIT * 3, ...rows.map((r) => r.total));
          return (
            <table>
              <thead><tr><th>고객</th><th>거래일</th><th className="wide">하루 합계</th><th>상태</th><th>처리</th></tr></thead>
              <tbody>
                {rows.map((r) => {
                  const todo = r.state === 'PENDING' || r.state === 'CHANGED_AFTER_REPORT';
                  return (
                    <tr key={`${r.customerId}-${r.tradeOn}-${r.direction}`}>
                      <td data-label="고객">{r.customerName}<br /><small>{r.direction === 'RECEIVED' ? '낸 현금' : '받은 현금'}</small></td>
                      <td data-label="거래일">{r.tradeOn}</td>
                      <td data-label="하루 합계">{won(r.total)}
                        <div className="meter"><i className={r.total >= LIMIT ? 'over' : ''} style={{ width: `${(r.total / max) * 100}%` }} /><u style={{ left: `${(LIMIT / max) * 100}%` }} /></div>
                      </td>
                      <td data-label="상태" className={todo ? 'hot' : ''}>{STATE[r.state]}{todo && r.dueOn && <><br />{dueLabel(r.dueOn)}</>}</td>
                      <td data-label="처리">{todo && me.role === 'STAFF' && <button className="btn" disabled={report.isPending} onClick={() => report.mutate(r)}>보고 완료 기록</button>}</td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          );
        }}
      </Loaded>
    </Page>
  );
}
