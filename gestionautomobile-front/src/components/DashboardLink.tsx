import { Link } from "react-router-dom";
import { useAuth } from "../hooks/useAuth";

/** Lien vers le tableau de bord, masqué pour ceux qui n'y ont pas accès. */
export default function DashboardLink({ label = "Retour au tableau de bord" }: { label?: string }) {
  const { can } = useAuth();
  if (!can("TABLEAU_DE_BORD_CONSULTER") && !can("STATISTIQUES_CONSULTER")) return null;
  return <Link to="/admin/dashboard">{label}</Link>;
}
