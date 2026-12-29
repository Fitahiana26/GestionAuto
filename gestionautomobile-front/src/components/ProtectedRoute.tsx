import type { ReactNode } from "react";
import { Link, Navigate, useLocation } from "react-router-dom";
import { useAuth } from "../hooks/useAuth";
import type { Permission } from "../types/Permission";
import { landingPath } from "../utils/permissions";

interface Props {
  /** CLIENT : réservé aux clients. STAFF : tout le personnel. SUPER_ADMIN : lui seul. */
  access: "CLIENT" | "STAFF" | "SUPER_ADMIN";
  /** Permissions exigées, toutes nécessaires. */
  permissions?: Permission[];
  children: ReactNode;
}

/**
 * Garde d'interface : masque les pages réservées aux utilisateurs non autorisés.
 * La vraie protection reste côté backend (droits vérifiés sur chaque requête) ;
 * cette garde évite seulement d'afficher des écrans inutilisables.
 */
export default function ProtectedRoute({ access, permissions = [], children }: Props) {
  const { user, role, isStaff, can, loading } = useAuth();
  const location = useLocation();

  if (loading) {
    return <main><p role="status">Vérification de la connexion…</p></main>;
  }

  if (!user) {
    const destination = `${location.pathname}${location.search}`;
    const loginPath = access === "CLIENT"
      ? `/login?redirect=${encodeURIComponent(destination)}`
      : "/admin";
    return <Navigate to={loginPath} replace />;
  }

  const allowed = (access === "STAFF" ? isStaff : role === access) && permissions.every(can);
  if (!allowed) {
    const back = isStaff ? landingPath(user) : "/home";
    return (
      <main>
        <h1>Accès refusé</h1>
        <p>Votre compte n’a pas les droits nécessaires pour consulter cette page.</p>
        {back !== location.pathname && <Link to={back}>Retour à l’accueil</Link>}
      </main>
    );
  }

  return <>{children}</>;
}
