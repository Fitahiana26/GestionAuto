import { createContext } from "react";
import type { AuthUser, LoginData, RegisterData } from "../types/Auth";

export interface AuthContextValue {
  /** Utilisateur connecté, ou null. */
  user: AuthUser | null;
  /** true tant que la session n'a pas été vérifiée auprès du serveur. */
  loading: boolean;
  /** Rôle normalisé en majuscules (ADMIN, CLIENT), ou null. */
  role: string | null;
  login: (data: LoginData) => Promise<void>;
  register: (data: RegisterData) => Promise<void>;
  logout: () => Promise<void>;
}

export const AuthContext = createContext<AuthContextValue | null>(null);
