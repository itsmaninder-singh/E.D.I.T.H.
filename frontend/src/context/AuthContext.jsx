import { createContext, useContext, useEffect, useState } from 'react';
import { jwtDecode } from 'jwt-decode';
import * as authApi from '../api/auth';

const AuthContext = createContext(null);

function decodeUser(token) {
  if (!token) return null;
  try {
    const claims = jwtDecode(token);
    return { userId: claims.sub, email: claims.email, role: claims.role };
  } catch {
    return null;
  }
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => decodeUser(localStorage.getItem('accessToken')));

  useEffect(() => {
    function onStorage() {
      setUser(decodeUser(localStorage.getItem('accessToken')));
    }
    window.addEventListener('storage', onStorage);
    return () => window.removeEventListener('storage', onStorage);
  }, []);

  async function login(email, password) {
    const data = await authApi.login(email, password);
    localStorage.setItem('accessToken', data.accessToken);
    localStorage.setItem('refreshToken', data.refreshToken);
    setUser(decodeUser(data.accessToken));
    return data;
  }

  async function register(email, password) {
    const data = await authApi.register(email, password);
    localStorage.setItem('accessToken', data.accessToken);
    localStorage.setItem('refreshToken', data.refreshToken);
    setUser(decodeUser(data.accessToken));
    return data;
  }

  function logout() {
    localStorage.clear();
    setUser(null);
  }

  return (
    <AuthContext.Provider value={{ user, login, register, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
}
