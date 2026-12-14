import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from 'react';
import { setUnauthorizedHandler, TOKEN_KEY } from '../api/client';
import { authApi, userApi } from '../api/endpoints';
import type { AuthConfig, AuthResponse, User } from '../api/types';

interface AuthState {
  user: User | null;
  loading: boolean;
  config: AuthConfig;
  login: (email: string, password: string) => Promise<void>;
  loginWithGoogle: (credential: string) => Promise<void>;
  register: (data: { name: string; email: string; password: string; phone?: string }) => Promise<void>;
  logout: () => void;
  deleteAccount: () => Promise<void>;
  setUser: (u: User) => void;
}

const AuthContext = createContext<AuthState | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [loading, setLoading] = useState(true);
  const [config, setConfig] = useState<AuthConfig>({ appName: 'FreshTrack', googleClientId: null });

  const logout = useCallback(() => {
    localStorage.removeItem(TOKEN_KEY);
    setUser(null);
  }, []);

  useEffect(() => {
    setUnauthorizedHandler(logout);
    authApi.config().then(setConfig).catch(() => {});
    if (!localStorage.getItem(TOKEN_KEY)) {
      setLoading(false);
      return;
    }
    userApi.me().then(setUser).catch(logout).finally(() => setLoading(false));
  }, [logout]);

  const signedIn = (res: AuthResponse) => {
    localStorage.setItem(TOKEN_KEY, res.token);
    setUser(res.user);
  };

  const login = async (email: string, password: string) => signedIn(await authApi.login(email, password));
  const loginWithGoogle = async (credential: string) => signedIn(await authApi.google(credential));
  const register = async (data: { name: string; email: string; password: string; phone?: string }) =>
    signedIn(await authApi.register(data));

  const deleteAccount = async () => {
    await userApi.deleteAccount();
    logout();
  };

  return (
    <AuthContext.Provider value={{ user, loading, config, login, loginWithGoogle, register, logout, deleteAccount, setUser }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
