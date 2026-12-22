import { useQueryClient } from '@tanstack/react-query';
import { createContext, useContext, useEffect, useState, type ReactNode } from 'react';
import { clearCredentials, setCredentials, setExpiredHandler } from './api/client';
import { api } from './api/endpoints';
import type { Me } from './api/types';

interface Auth {
  me: Me | null;
  login: (username: string, password: string) => Promise<void>;
  logout: () => void;
}

const AuthContext = createContext<Auth | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [me, setMe] = useState<Me | null>(null);
  const queryClient = useQueryClient();

  function logout() {
    clearCredentials();
    queryClient.clear(); // 다음 사람이 앞사람이 본 의심거래를 보지 못하게 지운다.
    setMe(null);
  }

  useEffect(() => {
    setExpiredHandler(logout);
    return () => setExpiredHandler(() => {});
  });

  async function login(username: string, password: string) {
    setCredentials(username, password);
    try {
      setMe(await api.me());
    } catch (e) {
      clearCredentials();
      throw e;
    }
  }

  return <AuthContext value={{ me, login, logout }}>{children}</AuthContext>;
}

export function useAuth(): Auth {
  const auth = useContext(AuthContext);
  if (!auth) throw new Error('AuthProvider 안에서만 쓸 수 있습니다.');
  return auth;
}

/** 로그인한 뒤에만 그리는 화면에서 쓴다. */
export function useMe(): Me {
  const { me } = useAuth();
  if (!me) throw new Error('로그인이 필요합니다.');
  return me;
}
