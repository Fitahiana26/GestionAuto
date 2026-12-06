import axios from "axios";

const API_BASE_URL = "/api";

<<<<<<< HEAD
// Le JWT n'est plus accessible au JavaScript : le serveur le pose dans un cookie
// HttpOnly que le navigateur envoie tout seul. On ne garde ici qu'un indicateur
// « session ouverte » (sans valeur secrète) pour l'affichage.
const SESSION_FLAG_KEY = "sessionActive";
const LEGACY_TOKEN_KEY = "accessToken";

// Nettoie le jeton laissé par les anciennes versions du site.
localStorage.removeItem(LEGACY_TOKEN_KEY);

let sessionActive = localStorage.getItem(SESSION_FLAG_KEY) === "1";

=======
/**
 * Le JWT est porté par un cookie HttpOnly posé par le backend : le JavaScript de la page
 * ne peut ni le lire ni le voler (contrairement à localStorage). Le navigateur l'envoie
 * automatiquement ; il suffit d'activer `withCredentials`.
 *
 * Le backend exige aussi l'en-tête X-Requested-With sur toute écriture authentifiée par cookie
 * (protection CSRF) : un site tiers ne peut pas l'ajouter sans autorisation CORS.
 */
>>>>>>> 4beba96291be76d3a5da2818137922fe476171aa
export const api = axios.create({
  baseURL: API_BASE_URL,
  withCredentials: true,
  headers: {
    "Content-Type": "application/json",
<<<<<<< HEAD
    // Exigé par le backend pour toute écriture authentifiée par cookie (anti-CSRF).
=======
>>>>>>> 4beba96291be76d3a5da2818137922fe476171aa
    "X-Requested-With": "XMLHttpRequest",
  },
});

<<<<<<< HEAD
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
=======
type UnauthorizedListener = () => void;
const unauthorizedListeners = new Set<UnauthorizedListener>();

/** Appelle `listener` quand une requête protégée est refusée (session absente ou expirée). */
export function onUnauthorized(listener: UnauthorizedListener): () => void {
  unauthorizedListeners.add(listener);
  return () => {
    unauthorizedListeners.delete(listener);
  };
}

api.interceptors.response.use(
  (response) => response,
  (error: unknown) => {
    if (axios.isAxiosError(error) && error.response?.status === 401) {
      // /auth/* : un 401 y est attendu (connexion refusée, pas encore connecté).
      const url = error.config?.url ?? "";
      if (!url.startsWith("/auth/")) {
        unauthorizedListeners.forEach((listener) => listener());
      }
>>>>>>> 4beba96291be76d3a5da2818137922fe476171aa
    }
    return Promise.reject(error);
  },
);
