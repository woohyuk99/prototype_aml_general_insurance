import { useQuery } from '@tanstack/react-query';
import { useState, type FormEvent } from 'react';
import { api } from '../api/endpoints';
import type { CreateUser, Role } from '../api/types';
import { useMe } from '../auth';
import { ErrorText, Field, Loaded, Page, Select, useSave } from '../components/ui';
import { options, ROLE } from '../lib/labels';

export function UsersPage() {
  const me = useMe();
  const users = useQuery({ queryKey: ['users'], queryFn: api.users });
  const disable = useSave((id: number) => api.disableUser(id));
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [displayName, setDisplayName] = useState('');
  const [role, setRole] = useState<Role>('STAFF');
  const create = useSave((u: CreateUser) => api.createUser(u), () => { setUsername(''); setPassword(''); setDisplayName(''); });

  function submit(e: FormEvent) {
    e.preventDefault();
    create.mutate({ username: username.trim(), password, displayName: displayName.trim(), role });
  }
  return (
    <Page title="사용자">
      <ErrorText error={disable.error} />
      <Loaded query={users}>
        {(list) => (
          <table>
            <thead><tr><th>아이디</th><th>이름</th><th>역할</th><th>상태</th><th>처리</th></tr></thead>
            <tbody>
              {list.map((u) => (
                <tr key={u.id}>
                  <td data-label="아이디">{u.username}</td><td data-label="이름">{u.displayName}</td><td data-label="역할">{ROLE[u.role]}</td>
                  <td data-label="상태">{u.enabled ? '사용 중' : '중지됨'}</td>
                  <td data-label="처리">{u.enabled && u.username !== me.username && <button className="btn" disabled={disable.isPending} onClick={() => disable.mutate(u.id)}>사용 중지</button>}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </Loaded>
      <h2>사용자 등록</h2>
      <form onSubmit={submit}>
        <div className="grid">
          <Field label="아이디(영문 소문자, 숫자)" value={username} pattern="[a-z0-9._\-]{3,50}" autoComplete="off" onChange={(e) => setUsername(e.target.value)} required />
          <Field label="비밀번호(12자 이상)" type="password" value={password} minLength={12} maxLength={72} autoComplete="new-password" onChange={(e) => setPassword(e.target.value)} required />
          <Field label="이름" value={displayName} maxLength={50} autoComplete="off" onChange={(e) => setDisplayName(e.target.value)} required />
          <Select label="역할" value={role} options={options(ROLE)} onPick={setRole} />
        </div>
        <ErrorText error={create.error} />
        <button className="btn primary" disabled={create.isPending}>사용자 등록</button>
      </form>
    </Page>
  );
}
