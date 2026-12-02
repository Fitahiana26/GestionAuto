import type { AuthResponse, LoginData, RegisterData } from "../types/Auth";
import { api, setAccessToken } from "./apiClient";

export const registerUser = async (payload: RegisterData): Promise<AuthResponse> => {
  const { data } = await api.post<AuthResponse>("/auth/register", payload);
  return data;
};



export const loginUser = async (payload: LoginData) => {
  const { data } = await api.post("/auth/login", payload);

  setAccessToken(data.accessToken);

  return data;
};