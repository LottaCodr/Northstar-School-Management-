import { createContext, useCallback, useContext, useMemo, useState } from 'react';
import { apiLogin, clearSession, demoSession, getSession, saveSession } from '../lib/api';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => getSession());

  const login = useCallback(async (username, password) => {
    try {
      const session = await apiLogin(username, password);
      saveSession(session);
      setUser(session);
      return session;
    } catch (e) {
      if (e.network) {
        // API unreachable → continue in demo mode with sample data.
        const session = demoSession(username);
        saveSession(session);
        setUser(session);
        return session;
      }
      throw e;
    }
  }, []);

  const logout = useCallback(() => {
    clearSession();
    setUser(null);
  }, []);

  const value = useMemo(() => ({ user, login, logout }), [user, login, logout]);
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  return useContext(AuthContext);
}
