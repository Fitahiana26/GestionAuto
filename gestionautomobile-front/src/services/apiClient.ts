import axios from "axios";

const API_BASE_URL = "/api";

/**
 * Le JWT est porté par un cookie HttpOnly posé par le backend : le JavaScript de la page
 * ne peut ni le lire ni le voler (contrairement à localStorage). Le navigateur l'envoie
 * automatiquement ; il suffit d'activer `withCredentials`.
 *
 * Le backend exige aussi l'en-tête X-Requested-With sur toute écriture authentifiée par cookie
 * (protection CSRF) : un site tiers ne peut pas l'ajouter sans autorisation CORS.
 */
export const api = axios.create({
  baseURL: API_BASE_URL,
  withCredentials: true,
  headers: {

    "X-Requested-With": "XMLHttpRequest",
  },
});

type UnauthorizedListener = () => void;
const unauthorizedListeners = new Set<UnauthorizedListener>();
const forbiddenListeners = new Set<UnauthorizedListener>();

/** Appelle `listener` quand une requête protégée est refusée (session absente ou expirée). */
export function onUnauthorized(listener: UnauthorizedListener): () => void {
  unauthorizedListeners.add(listener);
  return () => {
    unauthorizedListeners.delete(listener);
  };
}

/** Appelle `listener` quand le serveur refuse une action : les droits ont pu changer entre-temps. */
export function onForbidden(listener: UnauthorizedListener): () => void {
  forbiddenListeners.add(listener);
  return () => {
    forbiddenListeners.delete(listener);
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
    }
    if (axios.isAxiosError(error) && error.response?.status === 403
      && !(error.config?.url ?? "").startsWith("/auth/")) {
      forbiddenListeners.forEach((listener) => listener());
    }
    return Promise.reject(error);
  },
);
