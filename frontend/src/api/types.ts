// 백엔드의 Java record와 이름을 똑같이 맞춘다. 백엔드를 바꾸면 여기도 바꾼다.
export type Role = 'STAFF' | 'HEAD' | 'ADMIN';
export type CustomerType = 'INDIVIDUAL' | 'CORPORATION';
export type RiskGrade = 'LOW' | 'MEDIUM' | 'HIGH';
export type ContractForm = 'SELF' | 'FOR_OTHER';
export type CddTiming = 'EXEMPT' | 'BEFORE_CONTRACT' | 'AT_PAYOUT';
export type Product =
  | 'LONG_TERM_SAVINGS' | 'LONG_TERM_PROPERTY' | 'LONG_TERM_PROTECTION' | 'CARGO'
  | 'SURETY' | 'FIRE' | 'ACCIDENT' | 'AUTO';
export type TxnType = 'PREMIUM' | 'CLAIM' | 'SURRENDER' | 'REFUND' | 'PARTY_CHANGE';
export type Relation = 'SELF' | 'VERIFIED' | 'UNVERIFIED' | 'VENDOR';
export type Rule = 'R01' | 'R02' | 'R03' | 'R04' | 'R05' | 'R06' | 'R07' | 'R08' | 'R09';
export type Stage = 'UNDERWRITING' | 'PREMIUM' | 'CHANGE' | 'CLAIM' | 'REFUND';
export type CaseStatus =
  | 'NEW' | 'INVESTIGATING' | 'WAITING_APPROVAL' | 'REPORT_DECIDED' | 'REPORTED' | 'EXCLUDED';
export type Proposal = 'REPORT' | 'EXCLUDE';
export type CashDirection = 'RECEIVED' | 'PAID';
export type CtrState = 'NOT_REQUIRED' | 'PENDING' | 'REPORTED' | 'CHANGED_AFTER_REPORT';

export interface PageResponse<T> { items: T[]; page: number; size: number; total: number }

export interface Me { username: string; displayName: string; role: Role }

export interface UserView { id: number; username: string; displayName: string; role: Role; enabled: boolean }
export interface CreateUser { username: string; password: string; displayName: string; role: Role }

export interface CustomerView {
  id: number; name: string; type: CustomerType; riskScore: number; riskGrade: RiskGrade;
  lastCddOn: string | null; lastCddBy: string | null; nextCddOn: string | null;
  cddRequired: boolean; cddOverdue: boolean; requiredItems: string[];
}
export interface CreateCustomer {
  name: string; type: CustomerType; typeScore: number; countryScore: number; channelScore: number;
}

export interface ContractView {
  id: number; policyNo: string; customerId: number; product: Product; startOn: string;
  beneficiary: string | null; cddTiming: CddTiming;
}
export interface CreateContract {
  policyNo: string; customerId: number; product: Product; startOn: string; maturityRefund: boolean;
  surrenderRefund: boolean; form: ContractForm; beneficiary: string; routeScore: number;
}
export interface Created { contract: ContractView; newCaseIds: number[] }
export interface Judgement { timing: CddTiming; label: string }

export interface Txn {
  id: number; contractId: number; type: TxnType; tradeOn: string; amount: number;
  counterparty: string; relation: Relation; cash: boolean;
}
export interface CreateTxn {
  policyNo: string; type: TxnType; tradeOn: string; amount: number; counterparty: string;
  relation: Relation; cash: boolean; branch: string; beneficiaryVerified: boolean;
}
export interface Registered { txnIds: number[]; newCaseIds: number[] }

export interface CaseSummary {
  id: number; rule: Rule; title: string; stage: Stage; status: CaseStatus; customerName: string;
  amount: number; score: number; tradeOn: string; reportDueOn: string | null; version: number;
}
export interface CheckItem { no: number; label: string; checked: boolean }
export interface HistoryLine { at: string; actor: string; action: string; detail: string | null }
export interface CaseDetail {
  summary: CaseSummary; customerId: number; contractId: number; reason: string; transactions: Txn[];
  checks: CheckItem[]; opinion: string | null; assignee: string | null; proposal: Proposal | null;
  requestedBy: string | null; decidedBy: string | null; decidedOn: string | null;
  reportedOn: string | null; fiuReceiptNo: string | null; history: HistoryLine[];
}
export interface StageTotal { stage: Stage; label: string; count: number; amount: number }
export interface Dashboard {
  stages: StageTotal[]; nearestReportDueOn: string | null; dueCount: number; overdueCount: number;
}

export interface CtrView {
  customerId: number; customerName: string; tradeOn: string; direction: CashDirection; total: number;
  dueOn: string | null; state: CtrState;
}

export interface RuleView { rule: Rule; title: string; threshold: number; unit: string; enabled: boolean }
export interface RiskWeights { customerType: number; country: number; product: number; channel: number }
export interface HolidayBody { holidayOn: string; name: string }
export interface WatchView { id: number; name: string; reason: string | null }
export interface RescanResult { newCases: number }
