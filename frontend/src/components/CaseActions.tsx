import { useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { ApiError } from '../api/client';
import { api } from '../api/endpoints';
import type { CaseDetail, Proposal } from '../api/types';
import { useMe } from '../auth';
import { Check, ErrorText, Field, useSave } from './ui';

const MIN_OPINION = 10;

/**
 * 상태와 역할에 맞는 버튼만 보여준다. 실제 권한 검사는 백엔드가 다시 한다.
 * 저장할 때마다 version을 보내서, 그사이 다른 사람이 바꿨으면 409로 막힌다.
 */
export function CaseActions({ c }: { c: CaseDetail }) {
  const me = useMe();
  const { id, version, status } = c.summary;
  const staff = me.role === 'STAFF';
  const editing = staff && status === 'INVESTIGATING';

  // null이면 아직 손대지 않은 것이다. 이때는 서버 값을 그대로 보여준다.
  const [draft, setDraft] = useState<{ checks: number[]; opinion: string } | null>(null);
  const [receiptNo, setReceiptNo] = useState('');
  const [rejectReason, setRejectReason] = useState('');
  const saved = { checks: c.checks.filter((x) => x.checked).map((x) => x.no), opinion: c.opinion ?? '' };
  const value = draft ?? saved;
  const complete = value.checks.length === c.checks.length && value.opinion.trim().length >= MIN_OPINION;

  const run = useSave((work: () => Promise<CaseDetail>) => work(), () => { setDraft(null); setReloaded(false); });
  const conflict = run.error instanceof ApiError && run.error.status === 409;

  // 충돌이 나면 최신 내용만 다시 불러온다. 내가 쓰던 의견은 지우지 않고 저장된 의견과 나란히 보여준다.
  const queryClient = useQueryClient();
  const [reloaded, setReloaded] = useState(false);
  async function reload() {
    await queryClient.invalidateQueries();
    run.reset();
    setReloaded(true);
  }

  const save = () => api.writeOpinion(id, { version, ...value });
  const submit = async (proposal: Proposal) => {
    // 저장이 끝나면 version이 올라가므로 새 version으로 결재를 요청한다.
    const latest = draft ? await save() : c;
    return api.submitCase(id, latest.summary.version, proposal);
  };
  const toggle = (no: number, on: boolean) =>
    setDraft({ ...value, checks: on ? [...value.checks, no] : value.checks.filter((n) => n !== no) });

  return (
    <>
      <h2>확인 항목과 의견</h2>
      <div className="checks">
        {c.checks.map((x) => (
          <Check key={x.no} label={x.label} checked={value.checks.includes(x.no)} disabled={!editing}
            onChange={(e) => toggle(x.no, e.target.checked)} />
        ))}
      </div>
      {editing && reloaded && draft && (
        <div className="note">
          <strong>다른 사람이 저장한 의견</strong>
          <p className="saved">{c.opinion || '없음'}</p>
          <p className="muted">아래는 내가 쓰던 의견입니다. 저장하면 위 의견을 덮어씁니다.</p>
          <button className="btn" onClick={() => { setDraft(null); setReloaded(false); }}>내 의견 버리기</button>
        </div>
      )}
      {editing ? (
        <div className="field">
          <label htmlFor="opinion">조사 의견</label>
          <textarea id="opinion" maxLength={4000} value={value.opinion}
            placeholder="확인한 사실과 판단 근거를 적습니다. 10자 이상."
            onChange={(e) => setDraft({ ...value, opinion: e.target.value })} />
        </div>
      ) : <p className="opinion">{c.opinion || '아직 의견이 없습니다.'}</p>}

      <div className="actions">
        {staff && status === 'NEW' && (
          <button className="btn primary" disabled={run.isPending} onClick={() => run.mutate(() => api.startCase(id, version))}>조사 시작</button>
        )}
        {editing && (
          <>
            <button className="btn" disabled={run.isPending || !draft} onClick={() => run.mutate(save)}>의견 저장</button>
            <button className="btn primary" disabled={run.isPending || !complete} onClick={() => run.mutate(() => submit('REPORT'))}>보고 결재 요청</button>
            <button className="btn" disabled={run.isPending || !complete} onClick={() => run.mutate(() => submit('EXCLUDE'))}>보고 제외 요청</button>
            {!complete && <span className="muted">확인 항목과 의견을 모두 채우면 요청할 수 있습니다.</span>}
          </>
        )}
        {status === 'WAITING_APPROVAL' && (
          <p>{c.requestedBy} 담당자가 {c.proposal === 'EXCLUDE' ? '보고 제외를' : 'FIU 보고를'} 요청했습니다.{staff && ' 보고책임자 결재를 기다립니다.'}</p>
        )}
        {me.role === 'HEAD' && status === 'WAITING_APPROVAL' && (
          <>
            <button className="btn primary" disabled={run.isPending} onClick={() => run.mutate(() => api.approveCase(id, version))}>
              {c.proposal === 'EXCLUDE' ? '제외 승인' : '보고 결정'}
            </button>
            <form className="inline" onSubmit={(e) => { e.preventDefault(); run.mutate(() => api.rejectCase(id, version, rejectReason.trim())); }}>
              <Field label="반려 사유" value={rejectReason} maxLength={1000} onChange={(e) => setRejectReason(e.target.value)} />
              <button className="btn" disabled={run.isPending || !rejectReason.trim()}>반려</button>
            </form>
          </>
        )}
        {status === 'REPORT_DECIDED' && <p>{c.decidedOn}에 보고하기로 결정했습니다. 기한은 {c.summary.reportDueOn}입니다.</p>}
        {staff && status === 'REPORT_DECIDED' && (
          <form className="inline" onSubmit={(e) => { e.preventDefault(); run.mutate(() => api.markCaseReported(id, version, receiptNo.trim())); }}>
            <Field label="FIU 접수번호" value={receiptNo} maxLength={50} onChange={(e) => setReceiptNo(e.target.value)} />
            <button className="btn primary" disabled={run.isPending || !receiptNo.trim()}>보고 완료 기록</button>
          </form>
        )}
        {status === 'REPORTED' && <p>{c.reportedOn}에 보고했습니다. 접수번호 {c.fiuReceiptNo}</p>}
        {status === 'EXCLUDED' && <p>{c.decidedOn}에 보고하지 않기로 결정했습니다.</p>}
      </div>
      <ErrorText error={run.error} />
      {conflict && <button className="btn" onClick={() => void reload()}>최신 내용 불러오기</button>}
    </>
  );
}
