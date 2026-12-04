import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import axios from "axios";
import { getDashboardStats } from "../../services/dashboardService";
import type { DashboardStats } from "../../types/DashboardStats";
import { getApiErrorMessage } from "../../utils/errors";
import "./DashboardPage.css";

function getErrorMessage(error: unknown): string {
  if (axios.isAxiosError<{ detail?: string; message?: string }>(error)) {
    if (error.response?.status === 401) {
      return "Votre session a expiré. Reconnectez-vous pour consulter les statistiques.";
    }
    if (error.response?.status === 403) {
      return "L’accès au tableau de bord est réservé aux administrateurs.";
    }
    return getApiErrorMessage(error, "Impossible de charger les statistiques pour le moment.");
  }
  if (error instanceof Error) {
    return error.message;
  }
  return "Une erreur inattendue est survenue pendant le chargement.";
}

function formatAmount(amount: number): string {
  return `${new Intl.NumberFormat("fr-FR", { maximumFractionDigits: 2 }).format(amount)} Ar`;
}

export default function DashboardPage() {
  const [stats, setStats] = useState<DashboardStats | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [reloadKey, setReloadKey] = useState(0);
  const [period, setPeriod] = useState("");

  useEffect(() => {
    let active = true;

    async function loadStats() {
      const match = period ? /^(\d{4})-(0[1-9]|1[0-2])$/.exec(period) : null;
      if (period && !match) {
        setStats(null);
        setError("Choisissez un mois et une année valides.");
        setLoading(false);
        return;
      }

      const year = match ? Number(match[1]) : undefined;
      const month = match ? Number(match[2]) : undefined;
      setLoading(true);
      setError(null);
      setStats(null);
      try {
        const data = await getDashboardStats(month, year);
        if (active) {
          setStats(data);
        }
      } catch (requestError: unknown) {
        if (active) {
          setError(getErrorMessage(requestError));
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    }

    void loadStats();
    return () => {
      active = false;
    };
  }, [period, reloadKey]);

  const cards = stats
    ? [
        { label: "Nombre total de voitures", value: stats.totalVoitures.toLocaleString("fr-FR"), tone: "blue" },
        { label: "Voitures disponibles", value: stats.voituresDisponibles.toLocaleString("fr-FR"), tone: "green" },
        { label: "Voitures en transit", value: stats.voituresEnTransit.toLocaleString("fr-FR"), tone: "gold" },
        { label: "Chiffre d’affaires", value: formatAmount(stats.chiffreAffaires), tone: "blue" },
        { label: "Dépenses totales", value: formatAmount(stats.depensesTotales), tone: "red" },
        { label: "Bénéfice estimé", value: formatAmount(stats.benefice), tone: "green" },
        { label: "Total des ventes", value: stats.totalVentes.toLocaleString("fr-FR"), tone: "gold" },
      ]
    : [];
  const periodLabel = /^\d{4}-(0[1-9]|1[0-2])$/.test(period)
    ? new Intl.DateTimeFormat("fr-FR", { month: "long", year: "numeric" }).format(
        new Date(Number(period.slice(0, 4)), Number(period.slice(5, 7)) - 1, 1),
      )
    : "";

  return (
    <main className="dashboard-page">
      <header className="dashboard-header">
        <div>
          <p className="dashboard-eyebrow">Administration</p>
          <h1>Tableau de bord</h1>
          <p>Vue d’ensemble du stock et des résultats financiers.</p>
        </div>
        <div className="dashboard-actions">
          <button type="button" onClick={() => setReloadKey((key) => key + 1)} disabled={loading}>
            {loading ? "Actualisation…" : "Actualiser"}
          </button>
          <Link to="/admin/voitures">Gérer les voitures</Link>
          <Link to="/admin/voitures/nouvelle">Ajouter une voiture</Link>
          <Link to="/admin/import-voitures">Importer des voitures</Link>
          <Link to="/admin/medias/videos">Ajouter une vidéo</Link>
          <Link to="/admin/depenses">Gérer les dépenses</Link>
          <Link to="/admin/depenses?ajouter=1">Ajouter une dépense</Link>
          <Link to="/admin/messages">Consulter les messages</Link>
          <Link to="/admin/reservations/nouvelle">Créer une réservation</Link>
          <Link to="/admin/reservations/non-confirmees">Réservations non confirmées</Link>
          <Link to="/admin/reservations/avec-acompte">Réservations avec acompte</Link>
          <Link to="/admin/ventes-paiements">Ventes et paiements</Link>
          <Link to="/admin/entreprise">Informations du vendeur</Link>
        </div>
      </header>

      <div className="dashboard-period">
        <label htmlFor="dashboard-period">Filtrer par mois et année (facultatif)</label>
        <input
          id="dashboard-period"
          type="month"
          value={period}
          onChange={(event) => setPeriod(event.target.value)}
        />
        {period && (
          <button
            className="dashboard-period-reset"
            type="button"
            onClick={() => setPeriod("")}
            disabled={loading}
          >
            Afficher toutes les périodes
          </button>
        )}
        <span>Période : {periodLabel || "Toutes les périodes"}</span>
      </div>

      {loading && <p className="dashboard-status" role="status">Chargement des statistiques…</p>}
      {error && (
        <p className="dashboard-error" role="alert">
          {error}
          {error.includes("Reconnectez-vous") && (
            <> <Link to="/login?redirect=%2Fadmin%2Fdashboard">Se reconnecter</Link></>
          )}
        </p>
      )}
      {stats && (
        <section className="dashboard-grid" aria-label="Statistiques de gestion">
          {cards.map((card) => (
            <article className={`dashboard-card dashboard-card--${card.tone}`} key={card.label}>
              <h2>{card.label}</h2>
              <p>{card.value}</p>
            </article>
          ))}
        </section>
      )}
      {stats && (
        <p className="dashboard-note">
          {period
            ? "Les compteurs de voitures portent sur celles ajoutées pendant cette période, classées selon leur statut actuel. Le bénéfice soustrait les dépenses et le prix d’achat des voitures vendues pendant la période au chiffre d’affaires."
            : "Les compteurs affichent toutes les voitures. Le bénéfice global soustrait les dépenses et le prix d’achat des voitures vendues au chiffre d’affaires."}
        </p>
      )}
    </main>
  );
}
