import { useQuery } from '@tanstack/react-query';
import { useState, type FormEvent } from 'react';
import { api } from '../api/endpoints';
import type { ContractForm as Form, CreateContract, Product } from '../api/types';
import { today } from '../lib/format';
import { FORM, options, PRODUCT } from '../lib/labels';
import { NewCases } from './NewCases';
import { ErrorText, Field, Select, useSave } from './ui';

const YES_NO = [['y', '있음'], ['n', '없음']] as const;
type YesNo = 'y' | 'n';

export function ContractForm({ customerId }: { customerId: number }) {
  const [policyNo, setPolicyNo] = useState('');
  const [product, setProduct] = useState<Product>('LONG_TERM_SAVINGS');
  const [startOn, setStartOn] = useState(today());
  const [maturity, setMaturity] = useState<YesNo>('y');
  const [surrender, setSurrender] = useState<YesNo>('y');
  const [form, setForm] = useState<Form>('SELF');
  const [beneficiary, setBeneficiary] = useState('');
  const [routeScore, setRouteScore] = useState('0');
  const refund = { maturityRefund: maturity === 'y', surrenderRefund: surrender === 'y', form };

  const judgement = useQuery({ queryKey: ['judgement', refund], queryFn: () => api.judgeCdd(refund), staleTime: Infinity });
  const create = useSave((body: CreateContract) => api.createContract(body), () => setPolicyNo(''));

  function submit(e: FormEvent) {
    e.preventDefault();
    create.mutate({
      policyNo: policyNo.trim(), customerId, product, startOn, ...refund, beneficiary: beneficiary.trim(),
      routeScore: product === 'CARGO' ? Number(routeScore) : 0,
    });
  }
  return (
    <form onSubmit={submit}>
      <div className="grid">
        <Field label="증권번호" value={policyNo} maxLength={40} onChange={(e) => setPolicyNo(e.target.value)} required />
        <Select label="상품" value={product} options={options(PRODUCT)} onPick={setProduct} />
        <Field label="계약일" type="date" value={startOn} max={today()} onChange={(e) => setStartOn(e.target.value)} required />
        <Select label="만기환급금" value={maturity} options={YES_NO} onPick={setMaturity} />
        <Select label="중도해지 환급금" value={surrender} options={YES_NO} onPick={setSurrender} />
        <Select label="계약 형태" value={form} options={options(FORM)} onPick={setForm} />
        <Field label="수익자" value={beneficiary} maxLength={100} onChange={(e) => setBeneficiary(e.target.value)} />
        {product === 'CARGO' && (
          <Field label="항로 위험점수(0~100)" type="number" min={0} max={100} value={routeScore} onChange={(e) => setRouteScore(e.target.value)} required />
        )}
      </div>
      <p className="note">이 조건은 <strong>{judgement.data?.label ?? '판정하는 중'}</strong>입니다.</p>
      <ErrorText error={create.error ?? judgement.error} />
      <button className="btn primary" disabled={create.isPending || !policyNo.trim()}>계약 등록</button>
      {create.data && <NewCases ids={create.data.newCaseIds} />}
    </form>
  );
}
