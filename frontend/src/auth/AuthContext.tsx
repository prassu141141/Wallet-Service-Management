import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import { api, onUnauthorized } from '../api/client';

const STORAGE_KEY = 'wallet.token';

interface AuthContextValue {
  token: string | null;
  isAuthenticated: boolean;
  sessionExpired: boolean;
  login: (email: string, password: string) => Promise<void>;
  register: (email: string, password: string, fullName: string) => Promise<void>;
  logout: () => void;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  // sessionStorage keeps the user logged in across a page refresh, but not across browser sessions.
  // Trade-off: any script on the page could read it (XSS). A production app would prefer an httpOnly cookie.
  const [token, setToken] = useState<string | null>(() => sessionStorage.getItem(STORAGE_KEY));
  const [sessionExpired, setSessionExpired] = useState(false);

  const logout = useCallback(() => {
    sessionStorage.removeItem(STORAGE_KEY);
    setToken(null);
  }, []);

  // If any API call comes back 401 while logged in, the token has expired
  useEffect(() => {
    onUnauthorized(() => {
      logout();
      setSessionExpired(true);
    });
    return () => onUnauthorized(null);
  }, [logout]);

  const login = useCallback(async (email: string, password: string) => {
    const response = await api.login(email, password);
    sessionStorage.setItem(STORAGE_KEY, response.accessToken);
    setSessionExpired(false);
    setToken(response.accessToken);
  }, []);

  const register = useCallback(
    async (email: string, password: string, fullName: string) => {
      await api.register(email, password, fullName);
      await login(email, password);
    },
    [login],
  );

  // useMemo so consumers only re-render when something they read actually changes
  const value = useMemo<AuthContextValue>(
    () => ({ token, isAuthenticated: token !== null, sessionExpired, login, register, logout }),
    [token, sessionExpired, login, register, logout],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used inside an AuthProvider');
  }
  return context;
}
