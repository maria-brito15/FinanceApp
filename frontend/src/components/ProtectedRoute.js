import { Navigate, Outlet } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { PageLoading } from './Spinner';

/** Renders nested routes only for authenticated users; anonymous visitors are sent to /login. */
export function ProtectedRoute() {
  const { status } = useAuth();
  if (status === 'loading') return <PageLoading />;
  return status === 'authenticated' ? <Outlet /> : <Navigate to="/login" replace />;
}

/** Keeps logged-in users away from the login and registration screens. */
export function PublicOnlyRoute() {
  const { status } = useAuth();
  if (status === 'loading') return <PageLoading />;
  return status === 'authenticated' ? <Navigate to="/dashboard" replace /> : <Outlet />;
}
