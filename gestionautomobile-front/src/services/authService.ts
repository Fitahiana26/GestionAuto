import type { AuthResponse, AuthUser, LoginData, RegisterData } from "../types/Auth";
import { api } from "./apiClient";

// Le token JWT arrive dans un cookie HttpOnly (Set-Cookie) : on ne le lit ni ne le stocke.
// Le corps de la réponse contient aussi l'utilisateur, seule donnée utilisée ici.

export const registerUser = async (payload: RegisterData): Promise<AuthUser> => {
  const { data } = await api.post<AuthResponse>("/auth/register", payload);
  return data.user;
};

export const loginUser = async (payload: LoginData): Promise<AuthUser> => {
  const { data } = await api.post<AuthResponse>("/auth/login", payload);
  return data.user;
};

/** Utilisateur de la session en cours, ou null si personne n'est connecté. */
export const fetchCurrentUser = async (): Promise<AuthUser | null> => {
  try {
    const { data } = await api.get<AuthUser>("/auth/me");
    return data;
  } catch {
    return null;
  }
};

/** Demande au serveur de supprimer le cookie de session. */
export const logoutUser = async (): Promise<void> => {
  await api.post("/auth/logout");
};
