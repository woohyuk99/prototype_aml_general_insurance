import { Navigate, Route, Routes } from 'react-router';
import { useAuth } from './auth';
import { Layout } from './components/Layout';
import { CaseDetailPage } from './pages/CaseDetailPage';
import { CaseListPage } from './pages/CaseListPage';
import { CtrPage } from './pages/CtrPage';
import { CustomerDetailPage } from './pages/CustomerDetailPage';
import { CustomerListPage } from './pages/CustomerListPage';
import { DashboardPage } from './pages/DashboardPage';
import { LoginPage } from './pages/LoginPage';
import { SettingsPage } from './pages/SettingsPage';
import { TransactionPage } from './pages/TransactionPage';
import { UsersPage } from './pages/UsersPage';

/** 역할에 없는 화면은 경로 자체를 만들지 않는다. */
export function App() {
  const { me } = useAuth();
  if (!me) return <LoginPage />;
  if (me.role === 'ADMIN') {
    return (
      <Routes>
        <Route element={<Layout />}>
          <Route path="/settings" element={<SettingsPage />} />
          <Route path="/users" element={<UsersPage />} />
          <Route path="*" element={<Navigate to="/settings" replace />} />
        </Route>
      </Routes>
    );
  }
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route path="/" element={<DashboardPage />} />
        <Route path="/cases" element={<CaseListPage />} />
        <Route path="/cases/:id" element={<CaseDetailPage />} />
        <Route path="/customers" element={<CustomerListPage />} />
        <Route path="/customers/:id" element={<CustomerDetailPage />} />
        <Route path="/ctr" element={<CtrPage />} />
        {me.role === 'STAFF' && <Route path="/transactions" element={<TransactionPage />} />}
        <Route path="*" element={<Navigate to="/" replace />} />
      </Route>
    </Routes>
  );
}
