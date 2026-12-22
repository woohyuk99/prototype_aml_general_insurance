import { NavLink, Outlet } from 'react-router';
import type { Role } from '../api/types';
import { useAuth, useMe } from '../auth';
import { COMPANY, SYSTEM } from '../lib/brand';
import { ROLE } from '../lib/labels';

const WORK: [string, string][] = [['/', '현황'], ['/cases', '의심거래'], ['/customers', '고객'], ['/ctr', '고액현금']];
const MENU: Record<Role, [string, string][]> = {
  STAFF: [...WORK, ['/transactions', '거래 등록']],
  HEAD: WORK,
  ADMIN: [['/settings', '설정'], ['/users', '사용자']],
};

export function Layout() {
  const { logout } = useAuth();
  const me = useMe();
  return (
    <>
      <header>
        <div className="wrap">
          <div className="top">
            <span className="logo"><strong>{COMPANY}</strong> <small>{SYSTEM}</small></span>
            <span className="row">{me.displayName} {ROLE[me.role]}
              <button className="btn light" onClick={logout}>로그아웃</button>
            </span>
          </div>
          <nav aria-label="업무 메뉴">
            {MENU[me.role].map(([to, name]) => <NavLink key={to} to={to} end={to === '/'}>{name}</NavLink>)}
          </nav>
        </div>
      </header>
      <main><Outlet /></main>
      <footer className="wrap muted">의심거래 보고 사실은 고객을 포함한 누구에게도 알려서는 안 됩니다.</footer>
    </>
  );
}
