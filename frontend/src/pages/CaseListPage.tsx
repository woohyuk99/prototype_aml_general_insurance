import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { useSearchParams } from 'react-router';
import { api } from '../api/endpoints';
import type { CaseStatus, Stage } from '../api/types';
import { CaseTable } from '../components/CaseTable';
import { Loaded, Page, Pager, Select } from '../components/ui';
import { options, STAGE, STATUS } from '../lib/labels';

/** 검색 조건을 주소에 둔다. 뒤로 가기를 눌러도 조건이 남는다. */
export function CaseListPage() {
  const [params, setParams] = useSearchParams();
  const status = params.get('status') ?? '';
  const stage = params.get('stage') ?? '';
  const page = Number(params.get('page') ?? 0) || 0;

  function change(key: string, value: string) {
    const next = new URLSearchParams(params);
    if (value) next.set(key, value);
    else next.delete(key);
    if (key !== 'page') next.delete('page');
    setParams(next);
  }

  const cases = useQuery({
    queryKey: ['cases', status, stage, page],
    queryFn: () => api.cases({ status: status ? [status as CaseStatus] : undefined, stage: (stage || undefined) as Stage | undefined, page }),
    placeholderData: keepPreviousData,
  });

  return (
    <Page title="의심거래">
      <div className="filters">
        <Select label="상태" value={status} options={[['', '처리 중 전체'], ...options(STATUS)]} onPick={(v) => change('status', v)} />
        <Select label="계약 단계" value={stage} options={[['', '전체 단계'], ...options(STAGE)]} onPick={(v) => change('stage', v)} />
      </div>
      <Loaded query={cases}>
        {(p) => (
          <>
            <CaseTable cases={p.items} />
            <Pager page={p.page} size={p.size} total={p.total} onPage={(n) => change('page', String(n))} />
          </>
        )}
      </Loaded>
    </Page>
  );
}
