import { useCallback, useEffect, useMemo, useState } from "react";
import type { ReactNode } from "react";
import type { AuthUser, LoginData, RegisterData } from "../types/Auth";
import { fetchCurrentUser, loginUser, logoutUser, registerUser } from "../services/authService";
import type { Permission } from "../types/Permission";
import { isStaffUser, roleOf } from "../utils/permissions";
import { onForbidden, onUnauthorized } from "../services/apiClient";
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

  const refresh = useCallback(async () => {
    const current = await fetchCurrentUser();
    if (current) setUser(current);
  }, []);

  // Action refusée : les permissions ont peut-être été modifiées, le menu doit suivre.
  useEffect(() => {
    return onForbidden(() => void refresh());
  }, [refresh]);

  const can = useCallback(
    (permission: Permission) => user?.permissions?.includes(permission) ?? false,
    [user],
  );

  const login = useCallback(async (data: LoginData) => {
    const loggedIn = await loginUser(data);
    setUser(loggedIn);
    return loggedIn;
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
      role: roleOf(user),
      isStaff: isStaffUser(user),
      can,
      refresh,
      login,
      register,
      logout,
    }),
    [user, loading, can, refresh, login, register, logout],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
