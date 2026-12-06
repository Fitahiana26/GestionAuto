<<<<<<< HEAD
import { useState } from "react";
import axios from "axios";
import type { AuthResponse, AuthUser, LoginData, RegisterData } from "../types/Auth";
import { loginUser, logoutUser, registerUser } from "../services/authService";

export function errorMessage(err: unknown, action: "login" | "register" = "login"): string {
  if (axios.isAxiosError(err)) {
    if (err.response?.status === 401) {
      return action === "register"
        ? "Inscription refusée par le serveur. Vérifiez l’API ou réessayez."
        : "Email ou mot de passe incorrect.";
    }
    if (err.response?.status === 409) return "Cet email est déjà utilisé.";
    if (err.response?.status === 429) {
      return action === "register"
        ? "Trop d’inscriptions depuis cette connexion. Réessayez plus tard."
        : "Trop de tentatives de connexion. Réessayez dans 15 minutes.";
    }
    if (err.response?.status === 400) {
      return action === "register"
        ? "Vérifiez le nom, l’email et le mot de passe (8 caractères minimum)."
        : "Veuillez remplir tous les champs obligatoires.";
    }
=======
import { useContext } from "react";
import { AuthContext } from "../context/authContext";
import type { AuthContextValue } from "../context/authContext";

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error("useAuth doit être utilisé à l'intérieur de <AuthProvider>.");
>>>>>>> 4beba96291be76d3a5da2818137922fe476171aa
  }
  return context;
}
<<<<<<< HEAD

export function useAuth() {
  const [user, setUser] = useState<AuthUser | null>(null);

  const save = (response: AuthResponse) => {
    setUser(response.user);
  };

  const login = async (data: LoginData) => save(await loginUser(data));
  const register = async (data: RegisterData) => save(await registerUser(data));

  const logout = async () => {
    await logoutUser();
    setUser(null);
  };

  return { user, login, register, logout };
}
=======
>>>>>>> 4beba96291be76d3a5da2818137922fe476171aa
