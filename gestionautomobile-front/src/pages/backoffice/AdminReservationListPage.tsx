import { useEffect, useState } from "react";
import axios from "axios";
import { Link } from "react-router-dom";
import DashboardLink from "../../components/DashboardLink";
import { cancelReservation, expireReservation, getPendingReservations } from "../../services/reservationService";
import type { Reservation } from "../../types/Reservation";
import { useAuth } from "../../hooks/useAuth";
import { getApiErrorMessage } from "../../utils/errors";
import "./AdminReservationListPage.css";

function carName(reservation: Reservation): string {
  const car = reservation.car;
  return [car.brand?.libelle, car.model].filter(Boolean).join(" ") || "Voiture";
}

function userName(reservation: Reservation): string {
  const name = [reservation.user?.firstName, reservation.user?.name].filter(Boolean).join(" ");
  return name || reservation.user?.email || "Utilisateur inconnu";
}

function isSoldCar(reservation: Reservation): boolean {
  return reservation.car.status?.id === "ST003";
}

/** Un autre client a versé un acompte ; la réservation se débloque s'il renonce. */
function isBlocked(reservation: Reservation): boolean {
  return reservation.car.status?.id === "ST002";
}

function formatDate(value: string | null | undefined): string {
  if (!value) return "Non renseignée";
  const date = new Date(`${value}T00:00:00`);
  if (Number.isNaN(date.getTime())) return "Date indisponible";
  return new Intl.DateTimeFormat("fr-FR", { dateStyle: "medium" }).format(date);
}

export default function AdminReservationListPage() {
  const { can } = useAuth();
  const canEdit = can("RESERVATIONS_MODIFIER");
  // Confirmer crée la vente et enregistre l'acompte.
  const canConfirm = can("VENTES_CREER") && can("PAIEMENTS_CREER");
  const [reservations, setReservations] = useState<Reservation[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [reloadKey, setReloadKey] = useState(0);
  const [expiringId, setExpiringId] = useState<string | null>(null);
  const [actionError, setActionError] = useState("");
  const [actionSuccess, setActionSuccess] = useState("");

  async function handleExpire(reservation: Reservation) {
    if (!window.confirm(`Expirer la réservation ${reservation.id} (${carName(reservation)}) ?`)) return;
    setExpiringId(reservation.id);
    setActionError("");
    setActionSuccess("");
    try {
      await expireReservation(reservation.id);
      setActionSuccess(`La réservation ${reservation.id} a été expirée.`);
      setReloadKey((key) => key + 1);
    } catch (requestError: unknown) {
      setActionError(getApiErrorMessage(requestError, "Impossible d’expirer la réservation."));
    } finally {
      setExpiringId(null);
    }
  }

  async function handleCancel(reservation: Reservation) {
    if (!window.confirm(`Annuler la réservation ${reservation.id} de ${userName(reservation)} (${carName(reservation)}) ?`)) return;
    setExpiringId(reservation.id);
    setActionError("");
    setActionSuccess("");
    try {
      await cancelReservation(reservation.id);
      setActionSuccess(`La réservation ${reservation.id} a été annulée.`);
      setReloadKey((key) => key + 1);
    } catch (requestError: unknown) {
      setActionError(getApiErrorMessage(requestError, "Impossible d’annuler la réservation."));
    } finally {
      setExpiringId(null);
    }
  }

  useEffect(() => {
    let active = true;

    async function loadReservations() {
      setLoading(true);
      setError("");
      try {
        const data = await getPendingReservations();
        if (active) setReservations(data);
      } catch (requestError: unknown) {
        if (active) {
          setError(
            axios.isAxiosError(requestError)
              ? getApiErrorMessage(requestError, "Impossible de charger les réservations.")
              : "Une erreur inattendue est survenue pendant le chargement.",
          );
        }
      } finally {
        if (active) setLoading(false);
      }
    }

    void loadReservations();
    return () => {
      active = false;
    };
  }, [reloadKey]);

  return (
    <main className="admin-reservations-page">
      <header className="admin-reservations-header">
        <div>
          <p className="admin-reservations-eyebrow">Administration</p>
          <h1>Réservations non confirmées</h1>
          <p>Liste des réservations actuellement en attente de confirmation.</p>
        </div>
        <div className="admin-reservations-actions">
          {can("RESERVATIONS_CREER") && <Link to="/admin/reservations/nouvelle">Créer une réservation</Link>}
          <button type="button" onClick={() => setReloadKey((key) => key + 1)} disabled={loading}>
            {loading ? "Actualisation…" : "Actualiser"}
          </button>
          <DashboardLink />
        </div>
      </header>

      {loading && <p role="status">Chargement des réservations…</p>}
      {error && <p className="admin-reservations-error" role="alert">{error}</p>}
      {actionError && <p className="admin-reservations-error" role="alert">{actionError}</p>}
      {actionSuccess && <p className="admin-reservations-success" role="status">{actionSuccess}</p>}
      {!loading && !error && reservations.length === 0 && (
        <p className="admin-reservations-empty">Aucune réservation non confirmée.</p>
      )}

      {!loading && !error && reservations.length > 0 && (
        <section className="admin-reservations-grid" aria-label="Liste des réservations non confirmées">
          {reservations.map((reservation) => (
            <article
              className={`admin-reservation-card${reservation.expired ? " admin-reservation-card--expired" : ""}`}
              key={reservation.id}
            >
              <p className="admin-reservation-status">
                {reservation.expired ? "Expirée" : isBlocked(reservation) ? "Bloquée" : reservation.status?.libelle || "Non confirmé"}
              </p>
              <h2>{carName(reservation)}</h2>

              <dl>
                <div>
                  <dt>Client</dt>
                  <dd>{userName(reservation)}</dd>
                </div>
                {reservation.user?.email && (
                  <div>
                    <dt>Email</dt>
                    <dd>{reservation.user.email}</dd>
                  </div>
                )}
                {reservation.user?.contact && (
                  <div>
                    <dt>Téléphone</dt>
                    <dd>{reservation.user.contact}</dd>
                  </div>
                )}
                <div>
                  <dt>Date de réservation</dt>
                  <dd>{formatDate(reservation.reservationDate)}</dd>
                </div>
                <div>
                  <dt>Date d’expiration</dt>
                  <dd>{formatDate(reservation.expirationDate)}</dd>
                </div>
              </dl>

              <Link to={`/voitures/${encodeURIComponent(reservation.car.id)}`}>
                Voir la fiche de la voiture
              </Link>
              {reservation.expired ? (
                <>
                  <p className="admin-reservation-expired-note">
                    La date d’expiration est dépassée : cette réservation ne peut plus être confirmée.
                  </p>
                  {canEdit && <button
                    type="button"
                    className="admin-reservation-expire"
                    onClick={() => void handleExpire(reservation)}
                    disabled={expiringId !== null}
                  >
                    {expiringId === reservation.id ? "Expiration…" : "Expirer la réservation"}
                  </button>}
                </>
              ) : isSoldCar(reservation) || isBlocked(reservation) ? (
                <>
                  <p className="admin-reservation-expired-note">
                    {isSoldCar(reservation)
                      ? "Cette voiture est déjà vendue : la réservation ne peut plus être confirmée."
                      : "Un autre client a versé un acompte pour cette voiture. La réservation se débloquera s’il renonce."}
                  </p>
                  {canEdit && <button
                    type="button"
                    className="admin-reservation-expire"
                    onClick={() => void handleCancel(reservation)}
                    disabled={expiringId !== null}
                  >
                    {expiringId === reservation.id ? "Annulation…" : "Annuler la réservation"}
                  </button>}
                </>
              ) : (
                <>
                  {canConfirm && <Link
                    className="admin-reservation-confirm"
                    to={`/admin/ventes/nouvelle?reservationId=${encodeURIComponent(reservation.id)}`}
                  >
                    Confirmer la réservation et créer la vente
                  </Link>}
                  {canEdit && <button
                    type="button"
                    className="admin-reservation-expire"
                    onClick={() => void handleCancel(reservation)}
                    disabled={expiringId !== null}
                  >
                    {expiringId === reservation.id ? "Annulation…" : "Annuler la réservation"}
                  </button>}
                </>
              )}
            </article>
          ))}
        </section>
      )}
    </main>
  );
}
