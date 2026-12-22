import { useQuery } from '@tanstack/react-query';
import { useState, type FormEvent } from 'react';
import { api } from '../api/endpoints';
import type { RiskWeights, RuleView } from '../api/types';
import { ErrorText, Field, Loaded, Page, useSave } from '../components/ui';

export function SettingsPage() {
  const rules = useQuery({ queryKey: ['rules'], queryFn: api.rules });
  const weights = useQuery({ queryKey: ['weights'], queryFn: api.weights });
  const rescan = useSave((_: void) => api.rescan());
  return (
    <Page title="설정" lead="기준이나 명단을 바꾼 뒤에는 전체 재점검을 눌러야 이미 등록된 거래에도 적용됩니다.">
      <div className="row">
        <button className="btn primary" disabled={rescan.isPending} onClick={() => rescan.mutate()}>{rescan.isPending ? '점검하는 중' : '전체 재점검'}</button>
        {rescan.data && <span role="status">새 의심거래 {rescan.data.newCases}건이 생겼습니다.</span>}
      </div>
      <ErrorText error={rescan.error} />
      <h2>탐지 기준</h2>
      <Loaded query={rules}>{(list) => <>{list.map((r) => <RuleRow key={`${r.rule}-${r.threshold}-${r.enabled}`} rule={r} />)}</>}</Loaded>
      <h2>위험평가 가중치</h2>
      <Loaded query={weights}>{(w) => <WeightForm key={JSON.stringify(w)} initial={w} />}</Loaded>
      <div className="two"><WatchList /><Holidays /></div>
    </Page>
  );
}

function RuleRow({ rule }: { rule: RuleView }) {
  const [threshold, setThreshold] = useState(String(rule.threshold));
  const [enabled, setEnabled] = useState(rule.enabled);
  const save = useSave((r: RuleView) => api.changeRule(r));
  const changed = Number(threshold) !== rule.threshold || enabled !== rule.enabled;
  return (
    <form className="rule" onSubmit={(e) => { e.preventDefault(); save.mutate({ ...rule, threshold: Number(threshold), enabled }); }}>
      <label className="check"><input type="checkbox" checked={enabled} onChange={(e) => setEnabled(e.target.checked)} />{rule.title}</label>
      {rule.unit ? (
        <span className="row"><input type="number" min={0} max={1_000_000} required aria-label={`${rule.title} 기준값`} value={threshold} onChange={(e) => setThreshold(e.target.value)} />{rule.unit}</span>
      ) : <span className="muted">명단과 이름 비교</span>}
      <button className="btn" disabled={!changed || save.isPending}>저장</button>
      <ErrorText error={save.error} />
    </form>
  );
}

const WEIGHT: [keyof RiskWeights, string][] = [['customerType', '고객 유형'], ['country', '국가·지역'], ['product', '상품'], ['channel', '판매 채널']];

function WeightForm({ initial }: { initial: RiskWeights }) {
  const [value, setValue] = useState(initial);
  const save = useSave((w: RiskWeights) => api.changeWeights(w));
  const sum = WEIGHT.reduce((total, [key]) => total + value[key], 0);
  return (
    <form onSubmit={(e) => { e.preventDefault(); save.mutate(value); }}>
      <div className="grid">
        {WEIGHT.map(([key, name]) => (
          <Field key={key} label={name} type="number" min={0} max={100} required value={value[key]} onChange={(e) => setValue({ ...value, [key]: Number(e.target.value) })} />
        ))}
      </div>
      <ErrorText error={save.error} />
      <button className="btn" disabled={save.isPending || sum === 0 || JSON.stringify(value) === JSON.stringify(initial)}>가중치 저장</button>
    </form>
  );
}

function WatchList() {
  const list = useQuery({ queryKey: ['watch'], queryFn: api.watchList });
  const [name, setName] = useState('');
  const [reason, setReason] = useState('');
  const add = useSave((_: void) => api.addWatch(name.trim(), reason.trim()), () => { setName(''); setReason(''); });
  const remove = useSave((id: number) => api.removeWatch(id));
  return (
    <section>
      <h2>요주의 명단</h2>
      <Loaded query={list}>
        {(rows) => rows.length === 0 ? <p className="muted">등록된 이름이 없습니다.</p> : (
          <ul className="lines">{rows.map((w) => (
            <li key={w.id}><span>{w.name} <small>{w.reason}</small></span><button className="link" onClick={() => remove.mutate(w.id)} aria-label={`${w.name} 삭제`}>삭제</button></li>
          ))}</ul>
        )}
      </Loaded>
      <form onSubmit={(e: FormEvent) => { e.preventDefault(); add.mutate(); }}>
        <Field label="이름" value={name} maxLength={100} onChange={(e) => setName(e.target.value)} required />
        <Field label="등재 사유" value={reason} maxLength={200} onChange={(e) => setReason(e.target.value)} />
        <ErrorText error={add.error ?? remove.error} />
        <button className="btn" disabled={add.isPending || !name.trim()}>명단에 추가</button>
      </form>
    </section>
  );
}

function Holidays() {
  const list = useQuery({ queryKey: ['holidays'], queryFn: api.holidays });
  const [on, setOn] = useState('');
  const [name, setName] = useState('');
  const add = useSave((_: void) => api.putHoliday({ holidayOn: on, name: name.trim() }), () => { setOn(''); setName(''); });
  const remove = useSave((date: string) => api.removeHoliday(date));
  return (
    <section>
      <h2>공휴일</h2>
      <Loaded query={list}>
        {(rows) => rows.length === 0 ? <p className="muted">등록된 공휴일이 없습니다.</p> : (
          <ul className="lines">{rows.map((h) => (
            <li key={h.holidayOn}><span>{h.holidayOn} <small>{h.name}</small></span><button className="link" onClick={() => remove.mutate(h.holidayOn)} aria-label={`${h.name} 삭제`}>삭제</button></li>
          ))}</ul>
        )}
      </Loaded>
      <form onSubmit={(e: FormEvent) => { e.preventDefault(); add.mutate(); }}>
        <Field label="날짜" type="date" value={on} onChange={(e) => setOn(e.target.value)} required />
        <Field label="공휴일 이름" value={name} maxLength={50} onChange={(e) => setName(e.target.value)} required />
        <ErrorText error={add.error ?? remove.error} />
        <button className="btn" disabled={add.isPending || !on || !name.trim()}>공휴일 추가</button>
      </form>
    </section>
  );
}
