import type { ReactNode } from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from './AuthContext';

/** Renders its children only for logged-in users; everyone else is sent to /login. */
export function ProtectedRoute({ children }: { children: ReactNode }) {
  const { isAuthenticated } = useAuth();
  const location = useLocation();

  if (!isAuthenticated) {
    // Remember where the user wanted to go so login can send them back
    return <Navigate to="/login" replace state={{ from: location }} />;
  }
  return <>{children}</>;
}
