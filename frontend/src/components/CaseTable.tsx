import { Link } from 'react-router';
import type { CaseSummary } from '../api/types';
import { dueLabel, won } from '../lib/format';
import { STAGE, STATUS } from '../lib/labels';

export function CaseTable({ cases }: { cases: CaseSummary[] }) {
  if (cases.length === 0) return <p className="empty">조건에 맞는 건이 없습니다.</p>;
  return (
    <table>
      <thead><tr><th>유형</th><th>고객</th><th>단계</th><th>상태</th><th className="num">금액</th><th className="num">위험점수</th></tr></thead>
      <tbody>
        {cases.map((c) => (
          <tr key={c.id}>
            <td data-label="유형"><Link to={`/cases/${c.id}`}>{c.title}</Link><br /><small>거래일 {c.tradeOn}</small></td>
            <td data-label="고객">{c.customerName}</td>
            <td data-label="단계">{STAGE[c.stage]}</td>
            <td data-label="상태" className={c.reportDueOn ? 'hot' : ''}>{STATUS[c.status]}{c.reportDueOn && <><br />{dueLabel(c.reportDueOn)}</>}</td>
            <td data-label="금액" className="num">{won(c.amount)}</td>
            <td data-label="위험점수" className="num">{c.score}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
