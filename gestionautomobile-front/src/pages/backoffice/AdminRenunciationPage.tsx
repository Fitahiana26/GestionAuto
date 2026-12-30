import { useEffect, useState, type FormEvent } from "react";
import { Link } from "react-router-dom";
import DashboardLink from "../../components/DashboardLink";
import { cancelSale, getSales } from "../../services/saleService";
import type { Sale } from "../../types/Sale";
import { useAuth } from "../../hooks/useAuth";
import { getApiErrorMessage } from "../../utils/errors";
import { formatPrice } from "../../utils/carDisplay";
import { saleRemaining, saleStatus } from "../../utils/saleStatus";
import "./AdminReservationListPage.css";
import "./AdminRenunciationPage.css";

const DEFAULT_REASON = "Le client renonce à l’achat";

function carName(sale: Sale): string {
  return [sale.car.brand?.libelle, sale.car.model].filter(Boolean).join(" ") || "Voiture";
}

function clientName(sale: Sale): string {
  return [sale.user?.firstName, sale.user?.name].filter(Boolean).join(" ") || sale.user?.email || "Client inconnu";
}

function deposit(sale: Sale): number {
  return sale.sellingPrice - saleRemaining(sale);
}

function formatDate(value: string | null | undefined): string {
  if (!value) return "Non renseignée";
  const date = new Date(value.length === 10 ? `${value}T00:00:00` : value);
  if (Number.isNaN(date.getTime())) return "Date indisponible";
  return new Intl.DateTimeFormat("fr-FR", { dateStyle: "medium" }).format(date);
}

/** Même règle que le serveur : la date limite de paiement doit être dépassée. */
function isDue(sale: Sale): boolean {
  if (!sale.dueDate) return true;
  const today = new Date();
  today.setHours(0, 0, 0, 0);
  return new Date(`${sale.dueDate}T00:00:00`) < today;
}

export default function AdminRenunciationPage() {
  const { can } = useAuth();
  const canCancel = can("VENTES_MODIFIER");
  const [sales, setSales] = useState<Sale[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [reloadKey, setReloadKey] = useState(0);
  const [openId, setOpenId] = useState<string | null>(null);
  const [reason, setReason] = useState(DEFAULT_REASON);
  const [saving, setSaving] = useState(false);
  const [actionError, setActionError] = useState("");
  const [success, setSuccess] = useState("");

  useEffect(() => {
    let active = true;

    async function load() {
      setLoading(true);
      setError("");
      try {
        const data = await getSales();
        if (active) setSales(data);
      } catch (requestError: unknown) {
        if (active) setError(getApiErrorMessage(requestError, "Impossible de charger les ventes."));
      } finally {
        if (active) setLoading(false);
      }
    }

    void load();
    return () => {
      active = false;
    };
  }, [reloadKey]);

  function openForm(sale: Sale) {
    setOpenId(sale.id);
    setReason(DEFAULT_REASON);
    setActionError("");
    setSuccess("");
  }

  async function handleSubmit(event: FormEvent, sale: Sale) {
    event.preventDefault();
    setSaving(true);
    setActionError("");
    try {
      await cancelSale(sale.id, reason.trim());
      setOpenId(null);
      setSuccess(`Vente ${sale.id} annulée : ${formatPrice(deposit(sale))} conservés, ${carName(sale)} de nouveau disponible.`);
      setReloadKey((key) => key + 1);
    } catch (requestError: unknown) {
      setActionError(getApiErrorMessage(requestError, "Impossible d’annuler cette vente."));
    } finally {
      setSaving(false);
    }
  }

  const deposits = sales
    .filter((sale) => saleStatus(sale) === "ACOMPTE")
    .sort((first, second) => (first.dueDate ?? "").localeCompare(second.dueDate ?? ""));
  const cancelled = sales
    .filter((sale) => sale.cancelledAt)
    .sort((first, second) => (second.cancelledAt ?? "").localeCompare(first.cancelledAt ?? ""));

  return (
    <main className="admin-reservations-page">
      <header className="admin-reservations-header">
        <div>
          <p className="admin-reservations-eyebrow">Administration</p>
          <h1>Renonciations</h1>
          <p>Clients qui renoncent à l’achat après un acompte : l’acompte est conservé et la voiture redevient disponible.</p>
        </div>
        <div className="admin-reservations-actions">
          <button type="button" onClick={() => setReloadKey((key) => key + 1)} disabled={loading}>
            {loading ? "Actualisation…" : "Actualiser"}
          </button>
          <DashboardLink />
        </div>
      </header>

      {loading && <p role="status">Chargement…</p>}
      {error && <p className="admin-reservations-error" role="alert">{error}</p>}
      {success && <p className="admin-reservations-success" role="status">{success}</p>}

      {!loading && !error && (
        <>
          <section className="renunciation-section" aria-labelledby="renunciation-deposits">
            <h2 id="renunciation-deposits">Acomptes en cours</h2>
            <p>L’annulation est possible après la date limite de paiement.</p>
            {deposits.length === 0 ? (
              <p className="admin-reservations-empty">Aucun acompte en cours.</p>
            ) : (
              <div className="admin-reservations-grid">
                {deposits.map((sale) => (
                  <article className="admin-reservation-card" key={sale.id}>
                    <p className="admin-reservation-status">{isDue(sale) ? "Date limite dépassée" : "En attente du solde"}</p>
                    <h3>{carName(sale)}</h3>
                    <dl>
                      <div><dt>Client</dt><dd>{clientName(sale)}</dd></div>
                      <div><dt>Vente</dt><dd>{sale.id}</dd></div>
                      <div><dt>Acompte versé</dt><dd>{formatPrice(deposit(sale))}</dd></div>
                      <div><dt>Reste à payer</dt><dd>{formatPrice(saleRemaining(sale))}</dd></div>
                      <div><dt>Date limite</dt><dd>{formatDate(sale.dueDate)}</dd></div>
                    </dl>
                    {!isDue(sale) && (
                      <p className="renunciation-note">Annulation possible après le {formatDate(sale.dueDate)}.</p>
                    )}
                    {isDue(sale) && canCancel && openId !== sale.id && (
                      <button type="button" className="admin-reservation-expire" onClick={() => openForm(sale)} disabled={saving}>
                        Le client renonce
                      </button>
                    )}
                    {openId === sale.id && (
                      <form className="renunciation-form" onSubmit={(event) => void handleSubmit(event, sale)}>
                        <label htmlFor="renunciation-reason">Motif de l’annulation</label>
                        <input
                          id="renunciation-reason"
                          value={reason}
                          onChange={(event) => setReason(event.target.value)}
                          maxLength={255}
                          required
                        />
                        <p>
                          Les {formatPrice(deposit(sale))} restent acquis à RK, la voiture redevient disponible.
                          Cette action est définitive.
                        </p>
                        {actionError && <p className="admin-reservations-error" role="alert">{actionError}</p>}
                        <button type="submit" className="admin-reservation-expire" disabled={saving || !reason.trim()}>
                          {saving ? "Annulation…" : "Confirmer l’annulation"}
                        </button>
                        <button type="button" className="renunciation-back" onClick={() => setOpenId(null)} disabled={saving}>
                          Retour
                        </button>
                      </form>
                    )}
                  </article>
                ))}
              </div>
            )}
          </section>

          <section className="renunciation-section" aria-labelledby="renunciation-history">
            <h2 id="renunciation-history">Historique</h2>
            {cancelled.length === 0 ? (
              <p className="admin-reservations-empty">Aucune renonciation enregistrée.</p>
            ) : (
              <div className="admin-reservations-grid">
                {cancelled.map((sale) => (
                  <article className="admin-reservation-card" key={sale.id}>
                    <p className="admin-reservation-status">Vente {sale.id} annulée</p>
                    <h3>{carName(sale)}</h3>
                    <ol className="renunciation-steps">
                      <li>
                        <strong>Réservation confirmée</strong>
                        <span>Voiture réservée le {formatDate(sale.dateOfSale)}.</span>
                        <span>{clientName(sale)} a versé {formatPrice(deposit(sale))}.</span>
                      </li>
                      <li>
                        <strong>Annulation</strong>
                        <span>Réservation annulée le {formatDate(sale.cancelledAt)}{sale.cancelledBy ? ` par ${sale.cancelledBy}` : ""}.</span>
                        <span>Motif : {sale.cancelReason}</span>
                      </li>
                      <li>
                        <strong>Traitement de l’acompte : conservé par RK</strong>
                        <span>
                          Les {formatPrice(deposit(sale))} restent acquis à RK, sous réserve des conditions
                          contractuelles applicables.
                        </span>
                      </li>
                      <li>
                        <strong>Libération de la voiture</strong>
                        <span>Remise en vente : un autre client peut la réserver ou l’acheter.</span>
                        {sale.car.status?.libelle && <span>Statut actuel : {sale.car.status.libelle}</span>}
                      </li>
                    </ol>
                    <Link to={`/voitures/${encodeURIComponent(sale.car.id)}`}>Voir la fiche de la voiture</Link>
                  </article>
                ))}
              </div>
            )}
          </section>
        </>
      )}
    </main>
  );
}
