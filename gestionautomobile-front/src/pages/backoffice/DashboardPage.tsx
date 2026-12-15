import { useEffect, useMemo, useState } from "react";
import { Link } from "react-router-dom";
import axios from "axios";
import { getDashboardSeries, getDashboardStats } from "../../services/dashboardService";
import type { DashboardSeriesPoint, DashboardStats } from "../../types/DashboardStats";
import { getApiErrorMessage } from "../../utils/errors";
import {
  PERIOD_OPTIONS,
  getGranularity,
  getPeriodLabel,
  getRange,
  type PeriodPreset,
} from "../../utils/periode";
import DashboardCharts from "./DashboardChart";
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
  const [series, setSeries] = useState<DashboardSeriesPoint[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [reloadKey, setReloadKey] = useState(0);

  const [preset, setPreset] = useState<PeriodPreset>("year");
  const [customFrom, setCustomFrom] = useState("");
  const [customTo, setCustomTo] = useState("");

  const range = useMemo(
    () => getRange(preset, customFrom, customTo),
    [preset, customFrom, customTo]
  );
  const granularity = range ? getGranularity(range) : "mois";
  const periodLabel = getPeriodLabel(preset, range);

  function selectPreset(value: PeriodPreset) {
    if (value === "custom" && !customFrom && !customTo) {
      // Pré-remplit avec le mois en cours pour éviter un formulaire vide.
      const currentMonth = getRange("month", "", "");
      if (currentMonth) {
        setCustomFrom(currentMonth.from);
        setCustomTo(currentMonth.to);
      }
    }
    setPreset(value);
  }

  useEffect(() => {
    let active = true;

    async function loadData() {
      if (!range) {
        setStats(null);
        setSeries([]);
        setError(
          customFrom || customTo
            ? "Choisissez une date de début et une date de fin valides (début avant fin)."
            : null
        );
        setLoading(false);
        return;
      }

      setLoading(true);
      setError(null);
      setStats(null);
      setSeries([]);

      try {
        const [statsData, seriesData] = await Promise.all([
          getDashboardStats(range),
          getDashboardSeries(range, getGranularity(range)),
        ]);

        if (active) {
          setStats(statsData);
          setSeries(seriesData);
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

    void loadData();

    return () => {
      active = false;
    };
  }, [range, reloadKey, customFrom, customTo]);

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
          <Link to="/admin/ventes-paiements">Ventes et paiements</Link>
          <Link to="/admin/entreprise">Informations du vendeur</Link>
        </div>
      </header>

      <div className="dashboard-period">
        <div className="dashboard-presets" role="group" aria-label="Période d’analyse">
          {PERIOD_OPTIONS.map((option) => (
            <button
              key={option.value}
              type="button"
              className={`dashboard-preset${preset === option.value ? " is-active" : ""}`}
              aria-pressed={preset === option.value}
              onClick={() => selectPreset(option.value)}
              disabled={loading}
            >
              {option.label}
            </button>
          ))}
        </div>

        {preset === "custom" && (
          <div className="dashboard-custom">
            <label htmlFor="dashboard-from">Du</label>
            <input
              id="dashboard-from"
              type="date"
              value={customFrom}
              max={customTo || undefined}
              onChange={(event) => setCustomFrom(event.target.value)}
            />

            <label htmlFor="dashboard-to">au</label>
            <input
              id="dashboard-to"
              type="date"
              value={customTo}
              min={customFrom || undefined}
              onChange={(event) => setCustomTo(event.target.value)}
            />
          </div>
        )}
      </div>

      {!range && !error && (
        <p className="dashboard-status">Sélectionnez une date de début et une date de fin.</p>
      )}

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

      {stats && range && (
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

          <DashboardCharts series={series} range={range} granularity={granularity} />

          <section className="dashboard-panels">
            <article className="dashboard-panel">
              <h2>Répartition du stock</h2>

              <p className="dashboard-panel-sub">
                Voitures ajoutées {periodLabel}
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
                Ventes {periodLabel}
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
            Les compteurs de voitures portent sur celles ajoutées pendant cette période, classées selon leur statut actuel. Le bénéfice soustrait les dépenses et le prix d’achat des voitures vendues pendant la période au chiffre d’affaires.
          </p>
        </>
      )}
    </div>
  );
}
