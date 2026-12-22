import { useState, type FormEvent } from 'react';
import { useAuth } from '../auth';
import { ErrorText, Field } from '../components/ui';
import { COMPANY, SYSTEM } from '../lib/brand';

export function LoginPage() {
  const { login } = useAuth();
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<unknown>(null);
  const [busy, setBusy] = useState(false);

  async function submit(e: FormEvent) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await login(username.trim(), password);
    } catch (err) {
      setError(err);
      setBusy(false);
    }
  }

  return (
    <div className="login">
      <form onSubmit={submit}>
        <h1>{COMPANY}</h1>
        <p className="muted">{SYSTEM}</p>
        <Field label="아이디" value={username} onChange={(e) => setUsername(e.target.value)} autoComplete="username" required />
        <Field label="비밀번호" type="password" value={password} onChange={(e) => setPassword(e.target.value)} autoComplete="current-password" required />
        <ErrorText error={error} />
        <button className="btn primary" disabled={busy}>{busy ? '확인하는 중' : '로그인'}</button>
      </form>
    </div>
  );
}
