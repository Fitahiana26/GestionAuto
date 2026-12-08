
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
  return `${new Intl.NumberFormat("fr-FR", {
    maximumFractionDigits: 2,
  }).format(amount)} Ar`;
}

const ICONS: Record<string, string> = {
  car: "M5 17h14M3 13l2-6h14l2 6v4H3zM7.5 17v0M16.5 17v0",
  check: "M5 12l5 5L20 7",
  truck: "M3 7h11v9H3zM14 10h4l3 3v3h-7M7 19a1.5 1.5 0 1 0 0-.01M17 19a1.5 1.5 0 1 0 0-.01",
  cart: "M6 6h15l-2 9H8zM6 6L5 3H2M9 20h.01M18 20h.01",
  coin: "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM12 7v10M9.5 9.5C9.5 8.7 10.6 8 12 8s2.5.7 2.5 1.5S13.4 11 12 11s-2.5.7-2.5 1.5S10.6 14 12 14s2.5-.7 2.5-1.5",
  down: "M3 7l7 7 4-4 7 7M21 11v6h-6",
  up: "M3 17l7-7 4 4 7-7M15 7h6v6",
};

function CardIcon({ name }: { name: string }) {
  return (
    <svg
      viewBox="0 0 24 24"
      width="22"
      height="22"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.8"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      <path d={ICONS[name]} />
    </svg>
  );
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
      const match = period
        ? /^(\d{4})-(0[1-9]|1[0-2])$/.exec(period)
        : null;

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
      { label: "Voitures au total", value: stats.totalVoitures.toLocaleString("fr-FR"), tone: "blue", icon: "car" },
      { label: "Voitures disponibles", value: stats.voituresDisponibles.toLocaleString("fr-FR"), tone: "green", icon: "check" },
      { label: "Voitures en transit", value: stats.voituresEnTransit.toLocaleString("fr-FR"), tone: "gold", icon: "truck" },
      { label: "Total des ventes", value: stats.totalVentes.toLocaleString("fr-FR"), tone: "blue", icon: "cart" },
      { label: "Chiffre d’affaires", value: formatAmount(stats.chiffreAffaires), tone: "blue", icon: "coin" },
      { label: "Dépenses totales", value: formatAmount(stats.depensesTotales), tone: "red", icon: "down" },
      { label: "Bénéfice estimé", value: formatAmount(stats.benefice), tone: stats.benefice < 0 ? "red" : "green", icon: "up" },
    ]
    : [];

  const periodLabel = /^\d{4}-(0[1-9]|1[0-2])$/.test(period)
    ? new Intl.DateTimeFormat("fr-FR", {
      month: "long",
      year: "numeric",
    }).format(
      new Date(
        Number(period.slice(0, 4)),
        Number(period.slice(5, 7)) - 1,
        1
      )
    )
    : "";

  const percent = (part: number, total: number) =>
    total > 0 ? Math.min(100, (part / total) * 100) : 0;

  const otherCars = stats
    ? Math.max(
      0,
      stats.totalVoitures -
      stats.voituresDisponibles -
      stats.voituresEnTransit
    )
    : 0;

  const maxMoney = stats
    ? Math.max(
      stats.chiffreAffaires,
      stats.depensesTotales,
      Math.abs(stats.benefice),
      1
    )
    : 1;

  return (
    <div className="dashboard-page">
      <header className="dashboard-header">
        <div>
          <h1>Tableau de bord</h1>
          <p>Vue d’ensemble du stock et des résultats financiers.</p>
        </div>

        <div className="dashboard-actions">
          <button
            type="button"
            onClick={() => setReloadKey((key) => key + 1)}
            disabled={loading}
          >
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
        <label htmlFor="dashboard-period">
          Filtrer par mois et année (facultatif)
        </label>

        <input
          id="dashboard-period"
          type="month"
          value={period}
          onChange={(event) => setPeriod(event.target.value)}
        />

        {period && (
          <button
            className="dashboard-btn"
            type="button"
            onClick={() => setPeriod("")}
            disabled={loading}
          >
            Toutes les périodes
          </button>
        )}
      </div>

      {loading && (
        <p className="dashboard-status" role="status">
          Chargement des statistiques…
        </p>
      )}

      {error && (
        <p className="dashboard-error" role="alert">
          {error}
          {error.includes("Reconnectez-vous") && (
            <> <Link to="/login?redirect=%2Fadmin%2Fdashboard">Se reconnecter</Link></>
          )}
        </p>
      )}

      {stats && (
        <>
          <section className="dashboard-grid" aria-label="Statistiques de gestion">
            {cards.map((card) => (
              <article className="dashboard-card" key={card.label}>
                <div className="dashboard-card-text">
                  <h2>{card.label}</h2>
                  <p>{card.value}</p>
                </div>

                <span className={`dashboard-chip dashboard-chip--${card.tone}`}>
                  <CardIcon name={card.icon} />
                </span>
              </article>
            ))}
          </section>

          <section className="dashboard-panels">
            <article className="dashboard-panel">
              <h2>Répartition du stock</h2>

              <p className="dashboard-panel-sub">
                {periodLabel
                  ? `Voitures ajoutées en ${periodLabel}`
                  : "Toutes les voitures"}
              </p>

              <ul className="dashboard-bars">
                <li>
                  <div>
                    <span>Disponibles</span>
                    <strong>{stats.voituresDisponibles}</strong>
                  </div>
                  <div className="dashboard-track">
                    <i
                      className="is-green"
                      style={{
                        width: `${percent(stats.voituresDisponibles, stats.totalVoitures)}%`,
                      }}
                    />
                  </div>
                </li>

                <li>
                  <div>
                    <span>En transit</span>
                    <strong>{stats.voituresEnTransit}</strong>
                  </div>
                  <div className="dashboard-track">
                    <i
                      className="is-gold"
                      style={{
                        width: `${percent(stats.voituresEnTransit, stats.totalVoitures)}%`,
                      }}
                    />
                  </div>
                </li>

                <li>
                  <div>
                    <span>Autres statuts</span>
                    <strong>{otherCars}</strong>
                  </div>
                  <div className="dashboard-track">
                    <i
                      className="is-blue"
                      style={{
                        width: `${percent(otherCars, stats.totalVoitures)}%`,
                      }}
                    />
                  </div>
                </li>
              </ul>
            </article>

            <article className="dashboard-panel">
              <h2>Résultats financiers</h2>

              <p className="dashboard-panel-sub">
                {periodLabel
                  ? `Ventes de ${periodLabel}`
                  : "Toutes les ventes"}
              </p>

              <ul className="dashboard-bars">
                <li>
                  <div>
                    <span>Chiffre d’affaires</span>
                    <strong>{formatAmount(stats.chiffreAffaires)}</strong>
                  </div>
                  <div className="dashboard-track">
                    <i
                      className="is-blue"
                      style={{
                        width: `${percent(stats.chiffreAffaires, maxMoney)}%`,
                      }}
                    />
                  </div>
                </li>

                <li>
                  <div>
                    <span>Dépenses</span>
                    <strong>{formatAmount(stats.depensesTotales)}</strong>
                  </div>
                  <div className="dashboard-track">
                    <i
                      className="is-red"
                      style={{
                        width: `${percent(stats.depensesTotales, maxMoney)}%`,
                      }}
                    />
                  </div>
                </li>

                <li>
                  <div>
                    <span>Bénéfice</span>
                    <strong>{formatAmount(stats.benefice)}</strong>
                  </div>
                  <div className="dashboard-track">
                    <i
                      className={stats.benefice < 0 ? "is-red" : "is-green"}
                      style={{
                        width: `${percent(Math.abs(stats.benefice), maxMoney)}%`,
                      }}
                    />
                  </div>
                </li>
              </ul>
            </article>
          </section>

          <p className="dashboard-note">
            {period
              ? "Les compteurs de voitures portent sur celles ajoutées pendant cette période, classées selon leur statut actuel. Le bénéfice soustrait les dépenses et le prix d’achat des voitures vendues pendant la période au chiffre d’affaires."
              : "Les compteurs affichent toutes les voitures. Le bénéfice global soustrait les dépenses et le prix d’achat des voitures vendues au chiffre d’affaires."}
          </p>
        </>
      )}
    </div>
  );
}
