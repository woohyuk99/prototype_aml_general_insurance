import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router';
import { api } from '../api/endpoints';
import type { CreateCustomer, CustomerType } from '../api/types';
import { useMe } from '../auth';
import { ErrorText, Field, Loaded, Page, Pager, Select, useSave } from '../components/ui';
import { dueLabel } from '../lib/format';
import { CUSTOMER_TYPE, GRADE, options } from '../lib/labels';

export function CustomerListPage() {
  const me = useMe();
  const [name, setName] = useState('');
  const [page, setPage] = useState(0);
  const customers = useQuery({
    queryKey: ['customers', name, page], queryFn: () => api.customers({ name, page }), placeholderData: keepPreviousData,
  });
  return (
    <Page title="고객">
      {me.role === 'STAFF' && <details><summary>새 고객 등록</summary><CustomerForm /></details>}
      <Field label="이름 검색" type="search" value={name} onChange={(e) => { setName(e.target.value); setPage(0); }} />
      <Loaded query={customers}>
        {(p) => p.items.length === 0 ? <p className="empty">고객이 없습니다.</p> : (
          <>
            <table>
              <thead><tr><th>고객</th><th>위험등급</th><th>최근 확인일</th><th>다음 확인일</th></tr></thead>
              <tbody>
                {p.items.map((c) => (
                  <tr key={c.id}>
                    <td data-label="고객"><Link to={`/customers/${c.id}`}>{c.name}</Link> <small>{CUSTOMER_TYPE[c.type]}</small></td>
                    <td data-label="위험등급" className={c.riskGrade === 'HIGH' ? 'hot' : ''}>{GRADE[c.riskGrade]} {c.riskScore}점</td>
                    <td data-label="최근 확인일">{c.lastCddOn ?? '없음'}</td>
                    <td data-label="다음 확인일" className={c.cddOverdue ? 'hot' : ''}>
                      {!c.cddRequired ? '면제 계약만 보유' : c.nextCddOn ? `${c.nextCddOn} (${dueLabel(c.nextCddOn)})` : '지금 필요'}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
            <Pager page={p.page} size={p.size} total={p.total} onPage={setPage} />
          </>
        )}
      </Loaded>
    </Page>
  );
}

// 점수는 예시다. 회사의 위험평가 기준이 정해지면 바꾼다.
const TYPE_SCORE = [['20', '일반 개인'], ['45', '일반 법인'], ['60', '고액자산가·비영리법인'], ['95', '외국의 정치적 주요인물']] as const;
const COUNTRY_SCORE = [['20', '국내'], ['50', '해외'], ['95', '고위험 국가']] as const;
const CHANNEL_SCORE = [['25', '지점 대면'], ['35', '설계사·대리점'], ['65', '비대면']] as const;

function CustomerForm() {
  const navigate = useNavigate();
  const [name, setName] = useState('');
  const [type, setType] = useState<CustomerType>('INDIVIDUAL');
  const [typeScore, setTypeScore] = useState<string>('20');
  const [countryScore, setCountryScore] = useState<string>('20');
  const [channelScore, setChannelScore] = useState<string>('25');
  const create = useSave((body: CreateCustomer) => api.createCustomer(body), (c) => void navigate(`/customers/${c.id}`));

  function submit(e: FormEvent) {
    e.preventDefault();
    create.mutate({ name: name.trim(), type, typeScore: Number(typeScore), countryScore: Number(countryScore), channelScore: Number(channelScore) });
  }
  return (
    <form onSubmit={submit}>
      <div className="grid">
        <Field label="이름 또는 법인명" value={name} maxLength={100} onChange={(e) => setName(e.target.value)} required />
        <Select label="구분" value={type} options={options(CUSTOMER_TYPE)} onPick={setType} />
        <Select label="고객 유형" value={typeScore} options={TYPE_SCORE} onPick={setTypeScore} />
        <Select label="국가·지역" value={countryScore} options={COUNTRY_SCORE} onPick={setCountryScore} />
        <Select label="판매 채널" value={channelScore} options={CHANNEL_SCORE} onPick={setChannelScore} />
      </div>
      <ErrorText error={create.error} />
      <button className="btn primary" disabled={create.isPending || !name.trim()}>고객 등록</button>
    </form>
  );
}
