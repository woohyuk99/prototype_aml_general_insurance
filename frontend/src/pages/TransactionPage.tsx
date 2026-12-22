import { useState, type FormEvent } from 'react';
import { api } from '../api/endpoints';
import type { CreateTxn, Relation, TxnType } from '../api/types';
import { NewCases } from '../components/NewCases';
import { Check, ErrorText, Field, Page, Select, useSave } from '../components/ui';
import { CSV_HEADER, readCsvFile, toTransactions } from '../lib/csv';
import { parseAmount, today } from '../lib/format';
import { isPayout, options, RELATION, TXN_TYPE } from '../lib/labels';

export function TransactionPage() {
  const [bulk, setBulk] = useState(false);
  return (
    <Page title="거래 등록" lead="등록하는 즉시 탐지 기준으로 점검합니다. 등록한 거래는 고칠 수 없으니 저장하기 전에 확인하세요.">
      <div className="row tabs">
        <button className={bulk ? 'btn' : 'btn primary'} aria-pressed={!bulk} onClick={() => setBulk(false)}>한 건씩</button>
        <button className={bulk ? 'btn primary' : 'btn'} aria-pressed={bulk} onClick={() => setBulk(true)}>CSV로 한꺼번에</button>
      </div>
      {bulk ? <BulkForm /> : <SingleForm />}
    </Page>
  );
}

function SingleForm() {
  const [policyNo, setPolicyNo] = useState('');
  const [type, setType] = useState<TxnType>('PREMIUM');
  const [tradeOn, setTradeOn] = useState(today());
  const [amount, setAmount] = useState('');
  const [counterparty, setCounterparty] = useState('');
  const [relation, setRelation] = useState<Relation>('SELF');
  const [branch, setBranch] = useState('');
  const [cash, setCash] = useState(false);
  const [verified, setVerified] = useState(false);
  const create = useSave((t: CreateTxn) => api.createTransactions([t]), () => { setAmount(''); setVerified(false); });

  const change = type === 'PARTY_CHANGE';
  const value = change ? 0 : parseAmount(amount);

  function pickType(next: TxnType) {
    setType(next);
    if (next !== 'CLAIM' && relation === 'VENDOR') setRelation('SELF');
  }
  function submit(e: FormEvent) {
    e.preventDefault();
    create.mutate({
      policyNo: policyNo.trim(), type, tradeOn, amount: value, counterparty: counterparty.trim(), relation,
      cash: cash && !change, branch: branch.trim(), beneficiaryVerified: verified && isPayout(type),
    });
  }
  return (
    <form onSubmit={submit}>
      <div className="grid">
        <Field label="증권번호" value={policyNo} onChange={(e) => setPolicyNo(e.target.value)} required />
        <Select label="거래 유형" value={type} options={options(TXN_TYPE)} onPick={pickType} />
        <Field label="거래일" type="date" value={tradeOn} max={today()} onChange={(e) => setTradeOn(e.target.value)} required />
        {!change && <Field label="금액(원)" inputMode="numeric" value={amount} onChange={(e) => setAmount(e.target.value)} required />}
        <Field label={change ? '새 계약자·수익자' : isPayout(type) ? '돈 받는 사람' : '돈 낸 사람'} value={counterparty} maxLength={100}
          onChange={(e) => setCounterparty(e.target.value)} required />
        <Select label="계약자·수익자와의 관계" value={relation} onPick={setRelation}
          options={options(RELATION).filter(([key]) => key !== 'VENDOR' || type === 'CLAIM')} />
        <Field label="처리 지점" value={branch} maxLength={50} onChange={(e) => setBranch(e.target.value)} />
      </div>
      {!change && <Check label="현금 거래" checked={cash} onChange={(e) => setCash(e.target.checked)} />}
      {isPayout(type) && <Check label="수익자 고객확인을 마쳤음(타인을 위한 보험일 때 필요)" checked={verified} onChange={(e) => setVerified(e.target.checked)} />}
      {amount && Number.isNaN(value) && <p className="hot">금액은 숫자로 넣으세요.</p>}
      <ErrorText error={create.error} />
      <button className="btn primary" disabled={create.isPending || Number.isNaN(value)}>거래 등록</button>
      {create.data && <NewCases ids={create.data.newCaseIds} />}
    </form>
  );
}

function BulkForm() {
  const [text, setText] = useState('');
  const [errors, setErrors] = useState<string[]>([]);
  const create = useSave((list: CreateTxn[]) => api.createTransactions(list), () => setText(''));

  function submit(e: FormEvent) {
    e.preventDefault();
    const result = toTransactions(text);
    setErrors(result.errors);
    if (result.errors.length === 0) create.mutate(result.transactions);
  }
  return (
    <form onSubmit={submit}>
      <pre>{`${CSV_HEADER}\nL-1001,${today()},보험료 납입,9500000,김가상,본인,Y,강남지점,N`}</pre>
      <p className="muted">첫 줄은 제목 줄입니다. 한 줄이라도 잘못되면 모두 등록하지 않습니다.</p>
      <Field label="CSV 파일" type="file" accept=".csv,text/csv"
        onChange={async (e) => { const file = e.target.files?.[0]; if (file) setText(await readCsvFile(file)); }} />
      <div className="field">
        <label htmlFor="csv">또는 붙여넣기</label>
        <textarea id="csv" value={text} onChange={(e) => setText(e.target.value)} />
      </div>
      {errors.slice(0, 5).map((m) => <p key={m} className="hot" role="alert">{m}</p>)}
      {errors.length > 5 && <p className="hot">그 밖에 {errors.length - 5}줄</p>}
      <ErrorText error={create.error} />
      <button className="btn primary" disabled={create.isPending || !text.trim()}>모두 등록</button>
      {create.data && <NewCases ids={create.data.newCaseIds} />}
    </form>
  );
}
