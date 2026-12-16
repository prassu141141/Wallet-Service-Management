import { Link } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';

export function AppHeader() {
  const { isAuthenticated, logout } = useAuth();
  return (
    <header className="app-header">
      <Link to="/" className="brand">
        Wallet
      </Link>
      {isAuthenticated && (
        <button type="button" className="link-button" onClick={logout}>
          Log out
        </button>
      )}
    </header>
  );
}
