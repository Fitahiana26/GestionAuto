<<<<<<< HEAD
import type { AuthResponse, LoginData, RegisterData } from "../types/Auth";
import { api, setSessionActive } from "./apiClient";

// Le serveur répond avec un cookie HttpOnly qui contient le JWT : rien à stocker ici.
=======
import type { AuthResponse, AuthUser, LoginData, RegisterData } from "../types/Auth";
import { api } from "./apiClient";
>>>>>>> 4beba96291be76d3a5da2818137922fe476171aa

// Le token JWT arrive dans un cookie HttpOnly (Set-Cookie) : on ne le lit ni ne le stocke.
// Le corps de la réponse contient aussi l'utilisateur, seule donnée utilisée ici.

export const registerUser = async (payload: RegisterData): Promise<AuthUser> => {
  const { data } = await api.post<AuthResponse>("/auth/register", payload);
<<<<<<< HEAD
  setSessionActive(true);
  return data;
};

export const loginUser = async (payload: LoginData): Promise<AuthResponse> => {
  const { data } = await api.post<AuthResponse>("/auth/login", payload);
  setSessionActive(true);
  return data;
};

export const logoutUser = async (): Promise<void> => {
  try {
    await api.post("/auth/logout");
  } finally {
    setSessionActive(false);
  }
};
=======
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
>>>>>>> 4beba96291be76d3a5da2818137922fe476171aa
