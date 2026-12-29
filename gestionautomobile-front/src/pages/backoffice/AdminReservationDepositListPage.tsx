import { useEffect, useState } from "react";
import axios from "axios";
import { Link } from "react-router-dom";
import DashboardLink from "../../components/DashboardLink";
import { getReservationsWithDeposit } from "../../services/reservationService";
import { getSales } from "../../services/saleService";
import type { Reservation } from "../../types/Reservation";
import type { Sale } from "../../types/Sale";
import { useAuth } from "../../hooks/useAuth";
import { getApiErrorMessage } from "../../utils/errors";
import "./AdminReservationListPage.css";

function carName(reservation: Reservation): string {
  const car = reservation.car;
  return [car.brand?.libelle,  car.model].filter(Boolean).join(" ") || "Voiture";
}

function userName(reservation: Reservation): string {
  const name = [reservation.user?.firstName, reservation.user?.name].filter(Boolean).join(" ");
  return name || reservation.user?.email || "Utilisateur inconnu";
}

function formatDate(value: string | null | undefined): string {
  if (!value) return "Non renseignée";
  const date = new Date(`${value}T00:00:00`);
  if (Number.isNaN(date.getTime())) return "Date indisponible";
  return new Intl.DateTimeFormat("fr-FR", { dateStyle: "medium" }).format(date);
}

export default function AdminReservationDepositListPage() {
  const canPay = useAuth().can("PAIEMENTS_CREER");
  const [reservations, setReservations] = useState<Reservation[]>([]);
  const [sales, setSales] = useState<Sale[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    let active = true;

    async function loadReservations() {
      setLoading(true);
      setError("");
      try {
        const [data, loadedSales] = await Promise.all([getReservationsWithDeposit(),
          // Les ventes ne servent qu'au lien « Payer ».
          canPay ? getSales() : Promise.resolve([]),
        ]);
        if (active) {
          setReservations(data);
          setSales(loadedSales);
        }
      } catch (requestError: unknown) {
        if (active) {
          setError(
            axios.isAxiosError(requestError)
              ? getApiErrorMessage(requestError, "Impossible de charger les réservations avec acompte.")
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
  }, [reloadKey, canPay]);

  function saleFor(reservation: Reservation): Sale | undefined {
    return sales.find((sale) => sale.car.id === reservation.car.id && sale.user?.id === reservation.user?.id);
  }

  return (
    <main className="admin-reservations-page">
      <header className="admin-reservations-header">
        <div>
          <p className="admin-reservations-eyebrow">Administration</p>
          <h1>Réservations avec acompte</h1>
          <p>Réservations confirmées après l’enregistrement d’un paiement.</p>
        </div>
        <div className="admin-reservations-actions">
          <button type="button" onClick={() => setReloadKey((key) => key + 1)} disabled={loading}>
            {loading ? "Actualisation…" : "Actualiser"}
          </button>
          <DashboardLink />
        </div>
      </header>

      {loading && <p role="status">Chargement des réservations…</p>}
      {error && <p className="admin-reservations-error" role="alert">{error}</p>}
      {!loading && !error && reservations.length === 0 && (
        <p className="admin-reservations-empty">Aucune réservation avec acompte enregistré.</p>
      )}

      {!loading && !error && reservations.length > 0 && (
        <section className="admin-reservations-grid" aria-label="Réservations avec acompte enregistré">
          {reservations.map((reservation) => (
            <article className="admin-reservation-card" key={reservation.id}>
              <p className="admin-reservation-status">Acompte enregistré</p>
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
                  <dt>Statut</dt>
                  <dd>{reservation.status?.libelle || "Confirmée"}</dd>
                </div>
              </dl>

              <Link to={`/voitures/${encodeURIComponent(reservation.car.id)}`}>
                Voir la fiche de la voiture
              </Link>
              {(() => {
                const sale = saleFor(reservation);
                if (!sale || sale.remainingAmount === 0) return null;
                return (
                  <Link className="admin-reservation-pay-link" to={`/admin/paiement?saleId=${encodeURIComponent(sale.id)}`}>
                    Payer
                  </Link>
                );
              })()}
            </article>
          ))}
        </section>
      )}
    </main>
  );
}
