import type { ReactNode } from "react";
import { Link, Navigate, useLocation } from "react-router-dom";
import { useAuth } from "../hooks/useAuth";

interface Props {
  /** Rôle exigé (ADMIN, CLIENT). Sans valeur, il suffit d'être connecté. */
  role?: "ADMIN" | "CLIENT";
  children: ReactNode;
}

/**
 * Garde d'interface : masque les pages réservées aux utilisateurs non autorisés.
 * La vraie protection reste côté backend (rôles vérifiés sur chaque requête) ;
 * cette garde évite seulement d'afficher des écrans inutilisables.
 */
export default function ProtectedRoute({ role, children }: Props) {
  const { user, role: userRole, loading } = useAuth();
  const location = useLocation();

  if (loading) {
    return <main><p role="status">Vérification de la connexion…</p></main>;
  }

  if (!user) {
    const destination = `${location.pathname}${location.search}`;
    const loginPath = role === "ADMIN"
      ? "/admin"
      : `/login?redirect=${encodeURIComponent(destination)}`;
    return <Navigate to={loginPath} replace />;
  }

  if (role && userRole !== role) {
    return (
      <main>
        <h1>Accès refusé</h1>
        <p>Votre compte n’a pas les droits nécessaires pour consulter cette page.</p>
        <Link to="/home">Retour à l’accueil</Link>
      </main>
    );
  }

  return <>{children}</>;
}
