import { createContext, useContext, useEffect, useState, useCallback } from 'react';
import { authApi, farmerApi } from '../api/client';

const Ctx = createContext(null);
export const useAuth = () => useContext(Ctx);

export function AuthProvider({ children }) {
  const [farmer, setFarmer] = useState(null);
  const [loading, setLoading] = useState(!!localStorage.getItem('km_token'));

  useEffect(() => {
    if (!localStorage.getItem('km_token')) return;
    farmerApi.profile().then(setFarmer).catch(() => localStorage.removeItem('km_token')).finally(() => setLoading(false));
  }, []);

  const finish = (res) => { localStorage.setItem('km_token', res.token); setFarmer(res.farmer); return res.farmer; };
  const login = useCallback((b) => authApi.login(b).then(finish), []);
  const register = useCallback((b) => authApi.register(b).then(finish), []);
  const logout = useCallback(() => { localStorage.removeItem('km_token'); setFarmer(null); }, []);

  return <Ctx.Provider value={{ farmer, setFarmer, loading, login, register, logout }}>{children}</Ctx.Provider>;
}
