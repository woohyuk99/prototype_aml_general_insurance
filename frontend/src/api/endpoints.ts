import { request } from './client';
import type * as T from './types';

type Params = Record<string, string | number | boolean | string[] | undefined>;

function query(params: Params): string {
  const q = new URLSearchParams();
  for (const [key, value] of Object.entries(params)) {
    if (Array.isArray(value)) value.forEach((v) => q.append(key, v));
    else if (value !== undefined && value !== '') q.set(key, String(value));
  }
  const s = q.toString();
  return s && '?' + s;
}

const get = <R,>(path: string, params: Params = {}) => request<R>('GET', path + query(params));
const post = <R,>(path: string, body?: unknown) => request<R>('POST', path, body);
const put = <R,>(path: string, body: unknown) => request<R>('PUT', path, body);
const del = (path: string) => request<void>('DELETE', path);

/** 백엔드 API 목록. 화면은 fetch를 직접 쓰지 않고 이 객체만 쓴다. */
export const api = {
  me: () => get<T.Me>('/me'),

  dashboard: () => get<T.Dashboard>('/cases/dashboard'),
  cases: (p: { status?: T.CaseStatus[]; stage?: T.Stage; page?: number; size?: number }) =>
    get<T.PageResponse<T.CaseSummary>>('/cases', p),
  case: (id: number) => get<T.CaseDetail>(`/cases/${id}`),
  startCase: (id: number, version: number) => post<T.CaseDetail>(`/cases/${id}/start`, { version }),
  writeOpinion: (id: number, body: { version: number; checks: number[]; opinion: string }) =>
    put<T.CaseDetail>(`/cases/${id}/opinion`, body),
  submitCase: (id: number, version: number, proposal: T.Proposal) =>
    post<T.CaseDetail>(`/cases/${id}/submit`, { version, proposal }),
  approveCase: (id: number, version: number) => post<T.CaseDetail>(`/cases/${id}/approve`, { version }),
  rejectCase: (id: number, version: number, reason: string) =>
    post<T.CaseDetail>(`/cases/${id}/reject`, { version, reason }),
  markCaseReported: (id: number, version: number, fiuReceiptNo: string) =>
    post<T.CaseDetail>(`/cases/${id}/reported`, { version, fiuReceiptNo }),

  customers: (p: { name?: string; page?: number; size?: number }) =>
    get<T.PageResponse<T.CustomerView>>('/customers', p),
  customer: (id: number) => get<T.CustomerView>(`/customers/${id}`),
  createCustomer: (body: T.CreateCustomer) => post<T.CustomerView>('/customers', body),
  completeCdd: (id: number, checkedItems: string[]) =>
    post<T.CustomerView>(`/customers/${id}/cdd`, { checkedItems }),

  contracts: (customerId: number) => get<T.ContractView[]>('/contracts', { customerId }),
  createContract: (body: T.CreateContract) => post<T.Created>('/contracts', body),
  judgeCdd: (p: { maturityRefund: boolean; surrenderRefund: boolean; form: T.ContractForm }) =>
    get<T.Judgement>('/contracts/cdd-judgement', p),

  transactions: (contractId: number, page: number) =>
    get<T.PageResponse<T.Txn>>('/transactions', { contractId, page }),
  createTransactions: (transactions: T.CreateTxn[]) =>
    post<T.Registered>('/transactions/bulk', { transactions }),

  ctr: (from: string, to: string) => get<T.CtrView[]>('/ctr', { from, to }),
  markCtrReported: (r: T.CtrView) =>
    post<T.CtrView>('/ctr/reports', {
      customerId: r.customerId, tradeOn: r.tradeOn, direction: r.direction, total: r.total,
    }),

  rules: () => get<T.RuleView[]>('/settings/rules'),
  changeRule: (r: T.RuleView) =>
    put<T.RuleView>(`/settings/rules/${r.rule}`, { threshold: r.threshold, enabled: r.enabled }),
  weights: () => get<T.RiskWeights>('/settings/risk-weights'),
  changeWeights: (w: T.RiskWeights) => put<T.RiskWeights>('/settings/risk-weights', w),
  holidays: () => get<T.HolidayBody[]>('/settings/holidays'),
  putHoliday: (h: T.HolidayBody) => put<void>('/settings/holidays', h),
  removeHoliday: (on: string) => del(`/settings/holidays/${on}`),
  watchList: () => get<T.WatchView[]>('/settings/watch-list'),
  addWatch: (name: string, reason: string) => post<T.WatchView>('/settings/watch-list', { name, reason }),
  removeWatch: (id: number) => del(`/settings/watch-list/${id}`),
  rescan: () => post<T.RescanResult>('/settings/rescan'),

  users: () => get<T.UserView[]>('/users'),
  createUser: (body: T.CreateUser) => post<T.UserView>('/users', body),
  disableUser: (id: number) => post<T.UserView>(`/users/${id}/disable`),
};
