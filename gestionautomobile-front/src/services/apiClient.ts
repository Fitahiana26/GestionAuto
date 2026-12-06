import axios from "axios";

const API_BASE_URL = "/api";

// Le JWT n'est plus accessible au JavaScript : le serveur le pose dans un cookie
// HttpOnly que le navigateur envoie tout seul. On ne garde ici qu'un indicateur
// « session ouverte » (sans valeur secrète) pour l'affichage.
const SESSION_FLAG_KEY = "sessionActive";
const LEGACY_TOKEN_KEY = "accessToken";

// Nettoie le jeton laissé par les anciennes versions du site.
localStorage.removeItem(LEGACY_TOKEN_KEY);

let sessionActive = localStorage.getItem(SESSION_FLAG_KEY) === "1";

export const api = axios.create({
  baseURL: API_BASE_URL,
  withCredentials: true,
  headers: {
    "Content-Type": "application/json",
    // Exigé par le backend pour toute écriture authentifiée par cookie (anti-CSRF).
    "X-Requested-With": "XMLHttpRequest",
  },
});

export const setSessionActive = (active: boolean): void => {
  sessionActive = active;
  if (active) {
    localStorage.setItem(SESSION_FLAG_KEY, "1");
  } else {
    localStorage.removeItem(SESSION_FLAG_KEY);
  }
};

/** Vrai si l'utilisateur s'est connecté sur ce navigateur (la validité réelle est vérifiée par l'API). */
export const hasSession = (): boolean => sessionActive;

// Session expirée (le jeton dure 15 min) ou révoquée : on repasse en « déconnecté ».
api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (axios.isAxiosError(error) && error.response?.status === 401) {
      setSessionActive(false);
    }
    return Promise.reject(error);
  },
);
