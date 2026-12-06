import type { AuthResponse, LoginData, RegisterData } from "../types/Auth";
import { api, setSessionActive } from "./apiClient";

// Le serveur répond avec un cookie HttpOnly qui contient le JWT : rien à stocker ici.

export const registerUser = async (payload: RegisterData): Promise<AuthResponse> => {
  const { data } = await api.post<AuthResponse>("/auth/register", payload);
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
