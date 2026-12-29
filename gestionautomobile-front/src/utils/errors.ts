import axios from "axios";

/**
 * Message affichable pour une erreur d'appel API.
 * - 5xx et réponses illisibles : message générique (pas de détail technique du serveur) ;
 * - 4xx : message court du serveur s'il existe (par exemple « Email déjà utilisé »).
 * Le texte est affiché par React (échappé) : il ne peut pas injecter de HTML.
 */
export function getApiErrorMessage(error: unknown, fallback: string): string {
  if (!axios.isAxiosError<{ detail?: unknown; message?: unknown }>(error)) {
    return fallback;
  }
  if (!error.response) {
    return "Le serveur est injoignable. Réessayez dans quelques instants.";
  }

  const { status, data } = error.response;
  if (status === 429) {
    return "Trop de tentatives. Réessayez dans quelques instants.";
  }
  if (status >= 500) {
    return fallback;
  }

  const serverMessage = data?.detail ?? data?.message;
  return typeof serverMessage === "string" && serverMessage.length > 0 && serverMessage.length <= 200
    ? serverMessage
    : fallback;
}

/** Message pour les formulaires de connexion et d'inscription. */
export function authErrorMessage(err: unknown, action: "login" | "register" = "login"): string {
  if (axios.isAxiosError(err)) {
    const status = err.response?.status;
    if (status === 429) return "Trop de tentatives. Réessayez dans quelques instants.";
    if (status === 401) {
      return action === "register"
        ? "Inscription refusée par le serveur. Vérifiez vos informations ou réessayez."
        : "Email ou mot de passe incorrect.";
    }
    if (status === 403) return getApiErrorMessage(err, "Connexion refusée.");
    if (status === 409) return "Cet email est déjà utilisé.";
    if (status === 400) return getApiErrorMessage(err, "Veuillez vérifier les champs saisis.");
    if (!err.response) return "Le serveur est injoignable. Réessayez dans quelques instants.";
  }
  return "Une erreur est survenue.";
}
