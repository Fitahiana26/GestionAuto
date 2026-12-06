import { useCallback, useEffect, useMemo, useState } from "react";
import type { ReactNode } from "react";
import type { AuthUser, LoginData, RegisterData } from "../types/Auth";
import { fetchCurrentUser, loginUser, logoutUser, registerUser } from "../services/authService";
import { onUnauthorized } from "../services/apiClient";
import { AuthContext } from "./authContext";
import type { AuthContextValue } from "./authContext";

export default function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<AuthUser | null>(null);
  const [loading, setLoading] = useState(true);

  // Restaure la session au chargement : le cookie HttpOnly est envoyé automatiquement.
  useEffect(() => {
    let active = true;
    void fetchCurrentUser().then((current) => {
      if (!active) return;
      setUser(current);
      setLoading(false);
    });
    return () => {
      active = false;
    };
  }, []);

  // Session expirée ou refusée par le serveur sur un appel protégé : on repasse en anonyme.
  useEffect(() => {
    return onUnauthorized(() => setUser(null));
  }, []);

  const login = useCallback(async (data: LoginData) => {
    setUser(await loginUser(data));
  }, []);

  const register = useCallback(async (data: RegisterData) => {
    setUser(await registerUser(data));
  }, []);

  const logout = useCallback(async () => {
    try {
      await logoutUser();
    } finally {
      // Même si le serveur est injoignable, l'interface repasse en anonyme.
      setUser(null);
    }
  }, []);

  const value = useMemo<AuthContextValue>(
    () => ({
      user,
      loading,
      role: user?.role?.libelle?.trim().toUpperCase() ?? null,
      login,
      register,
      logout,
    }),
    [user, loading, login, register, logout],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
