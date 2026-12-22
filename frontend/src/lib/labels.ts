import type * as T from '../api/types';

export const PRODUCT: Record<T.Product, string> = {
  LONG_TERM_SAVINGS: '장기저축성보험', LONG_TERM_PROPERTY: '장기재물종합보험', LONG_TERM_PROTECTION: '장기보장성보험',
  CARGO: '적하보험', SURETY: '보증보험', FIRE: '화재보험', ACCIDENT: '일반상해보험', AUTO: '자동차보험',
};
export const TXN_TYPE: Record<T.TxnType, string> = {
  PREMIUM: '보험료 납입', CLAIM: '보험금 지급', SURRENDER: '해지환급금 지급', REFUND: '과오납 환급',
  PARTY_CHANGE: '계약자·수익자 변경',
};
export const RELATION: Record<T.Relation, string> = {
  SELF: '본인', VERIFIED: '관계 확인됨', UNVERIFIED: '관계 미확인', VENDOR: '정비·의료기관',
};
export const STATUS: Record<T.CaseStatus, string> = {
  NEW: '신규', INVESTIGATING: '조사 중', WAITING_APPROVAL: '결재 대기', REPORT_DECIDED: '보고 결정',
  REPORTED: '보고 완료', EXCLUDED: '보고 제외',
};
export const STAGE: Record<T.Stage, string> = {
  UNDERWRITING: '청약', PREMIUM: '납입', CHANGE: '변경', CLAIM: '보험금', REFUND: '해지·환급',
};
export const GRADE: Record<T.RiskGrade, string> = { LOW: '저위험', MEDIUM: '중위험', HIGH: '고위험' };
export const ROLE: Record<T.Role, string> = { STAFF: '담당자', HEAD: '보고책임자', ADMIN: '관리자' };
export const CUSTOMER_TYPE: Record<T.CustomerType, string> = { INDIVIDUAL: '개인', CORPORATION: '법인' };
export const FORM: Record<T.ContractForm, string> = { SELF: '계약자가 수익자', FOR_OTHER: '타인을 위한 보험' };
export const CDD_TIMING: Record<T.CddTiming, string> = {
  EXEMPT: '면제 대상', BEFORE_CONTRACT: '계약 체결 전 확인', AT_PAYOUT: '지급할 때 수익자 확인',
};

/** 라벨 표를 <select>에 넣을 [값, 이름] 목록으로 바꾼다. */
export function options<K extends string>(labels: Record<K, string>): [K, string][] {
  return Object.entries(labels) as [K, string][];
}

/** 이름으로 값을 찾는다. 없으면 undefined */
export function keyOf<K extends string>(labels: Record<K, string>, label: string): K | undefined {
  return options(labels).find(([, name]) => name === label)?.[0];
}

export const isPayout = (type: T.TxnType) => type === 'CLAIM' || type === 'SURRENDER' || type === 'REFUND';
