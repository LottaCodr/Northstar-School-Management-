import { createContext, useCallback, useContext, useMemo, useState } from 'react';
import { apiLogin, apiMfaVerify, clearSession, demoSession, getSession, saveSession } from '../lib/api';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => getSession());

  const login = useCallback(async (username, password) => {
    try {
      const result = await apiLogin(username, password);
      if (result.mfaRequired) return result; // caller collects the authenticator code next
      saveSession(result);
      setUser(result);
      return result;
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

  const completeMfa = useCallback(async (mfaToken, code) => {
    const session = await apiMfaVerify(mfaToken, code);
    saveSession(session);
    setUser(session);
    return session;
  }, []);

  const logout = useCallback(() => {
    clearSession();
    setUser(null);
  }, []);

  const value = useMemo(() => ({ user, login, completeMfa, logout }), [user, login, completeMfa, logout]);
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  return useContext(AuthContext);
}
