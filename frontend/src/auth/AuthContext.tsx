import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from "react";
import { api, sessionStore } from "../api/client";
import type { LoginResponse, ManagerProfile, Role, Session } from "../types";

interface AuthValue {
  session: Session | null;
  isAuthenticated: boolean;
  role: Role | null;
  login: (response: LoginResponse) => Session;
  logout: () => Promise<void>;
  updateProfile: (profile: ManagerProfile) => void;
}

const AuthContext = createContext<AuthValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [session, setSession] = useState<Session | null>(() => sessionStore.read());

  useEffect(() => {
    const onExpired = () => setSession(null);
    window.addEventListener("auth:expired", onExpired);
    return () => window.removeEventListener("auth:expired", onExpired);
  }, []);

  const login = useCallback((response: LoginResponse) => {
    if (!response.authenticated || !response.token || !response.role) {
      throw new Error("Неверный ответ авторизации");
    }
    const next: Session = {
      token: response.token,
      role: response.role,
      userId: response.userId ?? "",
      fio: response.fio ?? "",
    };
    sessionStore.write(next);
    setSession(next);
    return next;
  }, []);

  const logout = useCallback(async () => {
    try {
      await api.logout();
    } catch {
      // даже если сервер недоступен, локальную сессию очищаем
    } finally {
      sessionStore.clear();
      setSession(null);
    }
  }, []);

  const updateProfile = useCallback((profile: ManagerProfile) => {
    setSession((current) => {
      if (!current) return current;
      const next: Session = { ...current, fio: profile.fio };
      sessionStore.write(next);
      return next;
    });
  }, []);

  const value = useMemo<AuthValue>(
    () => ({
      session,
      isAuthenticated: Boolean(session),
      role: session?.role ?? null,
      login,
      logout,
      updateProfile,
    }),
    [session, login, logout, updateProfile],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthValue {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error("useAuth must be used inside AuthProvider");
  }
  return context;
}

export function homePath(role: Role | null): string {
  return role === "MANAGER" ? "/" : "/my";
}
