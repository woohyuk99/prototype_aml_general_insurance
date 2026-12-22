import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router';
import { api } from '../api/endpoints';
import type { Dashboard } from '../api/types';
import { CaseTable } from '../components/CaseTable';
import { Loaded } from '../components/ui';
import { dueLabel, won } from '../lib/format';

function headline(d: Dashboard): string {
  if (d.overdueCount > 0) return `FIU 보고기한이 지난 의심거래가 ${d.overdueCount}건 있습니다`;
  if (d.nearestReportDueOn) return `FIU에 보고할 의심거래 ${d.dueCount}건, ${dueLabel(d.nearestReportDueOn)}`;
  const open = d.stages.reduce((sum, s) => sum + s.count, 0);
  return open > 0 ? `처리할 의심거래가 ${open}건 있습니다` : '처리할 의심거래가 없습니다';
}

export function DashboardPage() {
  const dashboard = useQuery({ queryKey: ['dashboard'], queryFn: api.dashboard });
  const cases = useQuery({ queryKey: ['cases', 'top'], queryFn: () => api.cases({ size: 10 }) });
  return (
    <>
      <section className="hero">
        <div className="wrap">
          <Loaded query={dashboard}>
            {(d) => {
              const max = Math.max(...d.stages.map((s) => s.amount), 1);
              return (
                <>
                  <h1>{headline(d)}</h1>
                  <p>처리 중인 건을 보험계약 단계별 금액으로 나눴습니다. 막대를 누르면 해당 건만 봅니다.</p>
                  <div className="stages">
                    {d.stages.map((s) => (
                      <Link key={s.stage} to={`/cases?stage=${s.stage}`} className={s.amount === max ? 'most' : ''}>
                        <span className="col">
                          <b>{s.count}건</b>
                          <span>{s.amount ? won(s.amount) : '없음'}</span>
                          <i style={{ height: `${(s.amount / max) * 120}px` }} />
                        </span>
                        <strong>{s.label}</strong>
                      </Link>
                    ))}
                  </div>
                </>
              );
            }}
          </Loaded>
        </div>
      </section>
      <section className="wrap page">
        <h2>위험점수가 높은 건</h2>
        <Loaded query={cases}>{(p) => <CaseTable cases={p.items} />}</Loaded>
      </section>
    </>
  );
}
