import { useMutation, useQueryClient, type UseQueryResult } from '@tanstack/react-query';
import { useId, type InputHTMLAttributes, type ReactNode, type SelectHTMLAttributes } from 'react';

/** 불러오는 중, 실패, 성공을 한곳에서 나눠 그린다. */
export function Loaded<T>({ query, children }: { query: UseQueryResult<T>; children: (data: T) => ReactNode }) {
  if (query.data !== undefined) {
    return (
      <>
        {query.isError && <ErrorText error={query.error} />}
        {children(query.data)}
      </>
    );
  }
  if (query.isError) {
    return (
      <div className="empty">
        <ErrorText error={query.error} />
        <button className="btn" onClick={() => void query.refetch()}>다시 불러오기</button>
      </div>
    );
  }
  return <p className="muted">불러오는 중입니다.</p>;
}

export function ErrorText({ error }: { error: unknown }) {
  if (!error) return null;
  return <p className="hot" role="alert">{error instanceof Error ? error.message : '알 수 없는 오류입니다.'}</p>;
}

/** 저장 요청. 성공하면 화면의 모든 데이터를 다시 불러온다. */
export function useSave<V, R>(save: (value: V) => Promise<R>, onSuccess?: (result: R) => void) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: save,
    onSuccess: (result) => {
      void queryClient.invalidateQueries();
      onSuccess?.(result);
    },
  });
}

export function Page({ title, lead, children }: { title: string; lead?: string; children: ReactNode }) {
  return (
    <div className="wrap page">
      <h1>{title}</h1>
      {lead && <p className="lead">{lead}</p>}
      {children}
    </div>
  );
}

export function Field({ label, ...input }: { label: string } & InputHTMLAttributes<HTMLInputElement>) {
  const id = useId();
  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      <input id={id} {...input} />
    </div>
  );
}

type SelectProps<K extends string> = {
  label: string; value: K; options: readonly (readonly [K, string])[]; onPick: (value: K) => void;
} & Omit<SelectHTMLAttributes<HTMLSelectElement>, 'value' | 'onChange'>;

export function Select<K extends string>({ label, value, options, onPick, ...rest }: SelectProps<K>) {
  const id = useId();
  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      <select id={id} value={value} onChange={(e) => onPick(e.target.value as K)} {...rest}>
        {options.map(([key, name]) => <option key={key} value={key}>{name}</option>)}
      </select>
    </div>
  );
}

export function Check({ label, ...input }: { label: string } & InputHTMLAttributes<HTMLInputElement>) {
  return <label className="check"><input type="checkbox" {...input} />{label}</label>;
}

export function Pager({ page, size, total, onPage }: { page: number; size: number; total: number; onPage: (p: number) => void }) {
  const last = Math.max(0, Math.ceil(total / size) - 1);
  if (last === 0) return null;
  return (
    <div className="row pager">
      <button className="btn" disabled={page <= 0} onClick={() => onPage(page - 1)}>이전</button>
      <span>{page + 1} / {last + 1}</span>
      <button className="btn" disabled={page >= last} onClick={() => onPage(page + 1)}>다음</button>
    </div>
  );
}
