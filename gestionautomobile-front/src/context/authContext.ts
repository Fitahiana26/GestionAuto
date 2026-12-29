import { createContext } from "react";
import type { AuthUser, LoginData, RegisterData } from "../types/Auth";
import type { Permission } from "../types/Permission";

export interface AuthContextValue {
  /** Utilisateur connecté, ou null. */
  user: AuthUser | null;
  /** true tant que la session n'a pas été vérifiée auprès du serveur. */
  loading: boolean;
  /** Rôle normalisé en majuscules (SUPER_ADMIN, ADMIN, COMMERCIAL, COMPTABLE, CLIENT), ou null. */
  role: string | null;
  /** true pour tout compte du personnel, false pour un client. */
  isStaff: boolean;
  /** Indique si l'utilisateur possède cette permission. Le backend vérifie toujours de son côté. */
  can: (permission: Permission) => boolean;
  /** Relit le compte et ses permissions auprès du serveur. */
  refresh: () => Promise<void>;
  login: (data: LoginData) => Promise<AuthUser>;
  register: (data: RegisterData) => Promise<void>;
  logout: () => Promise<void>;
}

export const AuthContext = createContext<AuthContextValue | null>(null);
