import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import type { ReactNode } from 'react';
import { refreshSession, setSessionExpiredHandler, tokenStore } from '../api/client';
import { authApi } from '../api/endpoints';
import type { UserProfile } from '../api/types';
import { browserTimeZone } from '../lib/dateRange';

interface AuthContextValue {
  user: UserProfile | null;
  initializing: boolean;
  login: (email: string, password: string) => Promise<void>;
  register: (email: string, password: string, displayName: string) => Promise<void>;
  logout: () => Promise<void>;
  setUser: (user: UserProfile) => void;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserProfile | null>(null);
  const [initializing, setInitializing] = useState(true);

  useEffect(() => {
    setSessionExpiredHandler(() => setUser(null));
    return () => setSessionExpiredHandler(null);
  }, []);

  // Restore the session from the stored refresh token on first load.
  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        if (tokenStore.refreshToken()) {
          const auth = await refreshSession();
          if (!cancelled) setUser(auth.user);
        }
      } catch {
        // Stored token was expired or revoked; the user just signs in again.
      } finally {
        if (!cancelled) setInitializing(false);
      }
    })();
    return () => {
      cancelled = true;
    };
  }, []);

  const login = useCallback(async (email: string, password: string) => {
    const auth = await authApi.login({ email, password });
    tokenStore.setSession(auth);
    setUser(auth.user);
  }, []);

  const register = useCallback(async (email: string, password: string, displayName: string) => {
    const auth = await authApi.register({
      email,
      password,
      displayName,
      timeZone: browserTimeZone(),
    });
    tokenStore.setSession(auth);
    setUser(auth.user);
  }, []);

  const logout = useCallback(async () => {
    const refreshToken = tokenStore.refreshToken();
    if (refreshToken) {
      try {
        await authApi.logout(refreshToken);
      } catch {
        // Even if the server call fails, drop the local session.
      }
    }
    tokenStore.clear();
    setUser(null);
  }, []);

  const value = useMemo(
    () => ({ user, initializing, login, register, logout, setUser }),
    [user, initializing, login, register, logout],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext);
  if (!context) throw new Error('useAuth must be used inside AuthProvider');
  return context;
}
