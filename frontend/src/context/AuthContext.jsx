import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { authApi, settingsApi } from '../api/services';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => localStorage.getItem('hrsp_token'));
  const [user, setUser] = useState(() => {
    try {
      const raw = localStorage.getItem('hrsp_user');
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  });
  const [companySettings, setCompanySettings] = useState(null);
  const [loading, setLoading] = useState(Boolean(localStorage.getItem('hrsp_token')));

  const refreshSession = useCallback(async () => {
    const storedToken = localStorage.getItem('hrsp_token');
    if (!storedToken) {
      setLoading(false);
      return;
    }
    try {
      const [meData, settingsData] = await Promise.all([authApi.me(), settingsApi.get()]);
      setUser(meData);
      setCompanySettings(settingsData);
      localStorage.setItem('hrsp_user', JSON.stringify(meData));
    } catch {
      localStorage.removeItem('hrsp_token');
      localStorage.removeItem('hrsp_user');
      setToken(null);
      setUser(null);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    refreshSession();
  }, [refreshSession]);

  const login = async (credentials) => {
    const res = await authApi.login(credentials);
    localStorage.setItem('hrsp_token', res.token);
    localStorage.setItem('hrsp_user', JSON.stringify(res.user));
    setToken(res.token);
    setUser(res.user);
    try {
      const settingsData = await settingsApi.get();
      setCompanySettings(settingsData);
    } catch {
      // non-blocking
    }
    return res.user;
  };

  const logout = async () => {
    try {
      await authApi.logout();
    } catch {
      // ignore token errors on logout
    } finally {
      localStorage.removeItem('hrsp_token');
      localStorage.removeItem('hrsp_user');
      setToken(null);
      setUser(null);
      setCompanySettings(null);
    }
  };

  const hasRole = useCallback(
    (...roles) => {
      if (!user?.role) return false;
      return roles.includes(user.role);
    },
    [user]
  );

  return (
    <AuthContext.Provider
      value={{
        token,
        user,
        companySettings,
        setCompanySettings,
        loading,
        isAuthenticated: Boolean(token && user),
        login,
        logout,
        hasRole,
        refreshSession
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export const useAuth = () => {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
};
