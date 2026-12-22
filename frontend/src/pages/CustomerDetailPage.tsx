import { useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { Link, useParams } from 'react-router';
import { api } from '../api/endpoints';
import type { ContractView, CustomerView } from '../api/types';
import { useMe } from '../auth';
import { ContractForm } from '../components/ContractForm';
import { Check, ErrorText, Loaded, Pager, useSave } from '../components/ui';
import { dueLabel, won } from '../lib/format';
import { CDD_TIMING, CUSTOMER_TYPE, GRADE, PRODUCT, RELATION, TXN_TYPE } from '../lib/labels';

export function CustomerDetailPage() {
  const id = Number(useParams().id);
  const me = useMe();
  const customer = useQuery({ queryKey: ['customer', id], queryFn: () => api.customer(id) });
  const contracts = useQuery({ queryKey: ['contracts', id], queryFn: () => api.contracts(id) });
  return (
    <div className="wrap page">
      <p><Link to="/customers">고객 목록</Link></p>
      <Loaded query={customer}>
        {(c) => (
          <>
            <h1>{c.name}</h1>
            <p className="muted">{CUSTOMER_TYPE[c.type]}, {GRADE[c.riskGrade]} {c.riskScore}점</p>
            <h2>고객확인</h2>
            <p className={c.cddOverdue ? 'hot' : ''}>
              {!c.cddRequired ? '면제 계약만 있어 고객확인 대상이 아닙니다.'
                : c.nextCddOn ? `${c.lastCddOn}에 확인했습니다. 다음 확인일은 ${c.nextCddOn}(${dueLabel(c.nextCddOn)})입니다.`
                  : '아직 고객확인을 하지 않았습니다.'}
            </p>
            {me.role === 'STAFF' && <CddForm key={c.requiredItems.join()} customer={c} />}
          </>
        )}
      </Loaded>
      <h2>계약</h2>
      <Loaded query={contracts}>
        {(list) => list.length === 0 ? <p className="empty">등록된 계약이 없습니다.</p> : list.map((x) => <Contract key={x.id} contract={x} />)}
      </Loaded>
      {me.role === 'STAFF' && <details><summary>새 계약 등록</summary><ContractForm customerId={id} /></details>}
    </div>
  );
}

function CddForm({ customer }: { customer: CustomerView }) {
  const [checked, setChecked] = useState<string[]>([]);
  const complete = useSave((items: string[]) => api.completeCdd(customer.id, items), () => setChecked([]));
  return (
    <>
      <div className="checks">
        {customer.requiredItems.map((item) => (
          <Check key={item} label={item} checked={checked.includes(item)}
            onChange={(e) => setChecked(e.target.checked ? [...checked, item] : checked.filter((x) => x !== item))} />
        ))}
      </div>
      <ErrorText error={complete.error} />
      <button className="btn primary" disabled={complete.isPending || checked.length < customer.requiredItems.length}
        onClick={() => complete.mutate(checked)}>고객확인 완료</button>
    </>
  );
}

/** 펼쳤을 때만 거래를 불러온다. */
function Contract({ contract }: { contract: ContractView }) {
  const [open, setOpen] = useState(false);
  const [page, setPage] = useState(0);
  const txns = useQuery({
    queryKey: ['transactions', contract.id, page], queryFn: () => api.transactions(contract.id, page), enabled: open,
  });
  return (
    <details open={open} onToggle={(e) => setOpen(e.currentTarget.open)}>
      <summary>{contract.policyNo} {PRODUCT[contract.product]}</summary>
      <p className="muted">계약일 {contract.startOn}, 수익자 {contract.beneficiary || '미지정'}, 고객확인 {CDD_TIMING[contract.cddTiming]}</p>
      {open && (
        <Loaded query={txns}>
          {(p) => p.items.length === 0 ? <p>거래가 없습니다.</p> : (
            <>
              <table>
                <thead><tr><th>거래일</th><th>유형</th><th>상대방</th><th className="num">금액</th></tr></thead>
                <tbody>
                  {p.items.map((t) => (
                    <tr key={t.id}>
                      <td data-label="거래일">{t.tradeOn}</td>
                      <td data-label="유형">{TXN_TYPE[t.type]}{t.cash && <small> 현금</small>}</td>
                      <td data-label="상대방">{t.counterparty} <small className={t.relation === 'UNVERIFIED' ? 'hot' : ''}>{RELATION[t.relation]}</small></td>
                      <td data-label="금액" className="num">{t.amount ? won(t.amount) : ''}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
              <Pager page={p.page} size={p.size} total={p.total} onPage={setPage} />
            </>
          )}
        </Loaded>
      )}
    </details>
  );
}
