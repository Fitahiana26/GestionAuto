import { useEffect, useState } from "react";
import axios from "axios";
import { Link } from "react-router-dom";
import DashboardLink from "../../components/DashboardLink";
import { getConfirmedReservationsWithoutPayment, getReservationsWithDeposit } from "../../services/reservationService";
import { getSales } from "../../services/saleService";
import type { Reservation } from "../../types/Reservation";
import type { Sale } from "../../types/Sale";
import { useAuth } from "../../hooks/useAuth";
import { getApiErrorMessage } from "../../utils/errors";
import { saleRemaining } from "../../utils/saleStatus";
import { formatPrice } from "../../utils/carDisplay";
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
  const { can } = useAuth();
  const canPay = can("PAIEMENTS_CREER");
  const canSeeSales = can("VENTES_CONSULTER");
  const [reservations, setReservations] = useState<Reservation[]>([]);
  const [withoutPayment, setWithoutPayment] = useState<Reservation[]>([]);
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
        const [data, unpaid, loadedSales] = await Promise.all([
          getReservationsWithDeposit(),
          getConfirmedReservationsWithoutPayment(),
          // Les ventes donnent les montants et le lien « Payer ».
          canSeeSales ? getSales() : Promise.resolve([]),
        ]);
        if (active) {
          setReservations(data);
          setWithoutPayment(unpaid);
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
  }, [reloadKey, canSeeSales]);

  function saleFor(reservation: Reservation): Sale | undefined {
    return sales.find((sale) => !sale.cancelledAt && sale.car.id === reservation.car.id && sale.user?.id === reservation.user?.id);
  }

  return (
    <main className="admin-reservations-page">
      <header className="admin-reservations-header">
        <div>
          <p className="admin-reservations-eyebrow">Administration</p>
          <h1>Réservations avec acompte</h1>
          <p>Clients qui ont versé un acompte et doivent encore payer le reste.</p>
        </div>
        <div className="admin-reservations-actions">
          <button type="button" onClick={() => setReloadKey((key) => key + 1)} disabled={loading}>
            {loading ? "Actualisation…" : "Actualiser"}
          </button>
          {canSeeSales && <Link to="/admin/reservations/renonciations">Un client renonce</Link>}
          <DashboardLink />
        </div>
      </header>

      {loading && <p role="status">Chargement des réservations…</p>}
      {error && <p className="admin-reservations-error" role="alert">{error}</p>}
      {!loading && !error && reservations.length === 0 && (
        <p className="admin-reservations-empty">
          Aucun acompte en cours.
          {canSeeSales && <> Les ventes totalement payées sont dans <Link to="/admin/ventes-paiements">Ventes et paiements</Link>.</>}
        </p>
      )}

      {!loading && !error && reservations.length > 0 && (
        <section className="admin-reservations-grid" aria-label="Réservations avec acompte enregistré">
          {reservations.map((reservation) => {
            const sale = saleFor(reservation);
            const remaining = sale ? saleRemaining(sale) : 0;
            return (
            <article className="admin-reservation-card" key={reservation.id}>
              <p className="admin-reservation-status">Acompte partiel</p>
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
                {sale && (
                  <>
                    <div>
                      <dt>Prix de vente</dt>
                      <dd>{formatPrice(sale.sellingPrice)}</dd>
                    </div>
                    <div>
                      <dt>Déjà payé</dt>
                      <dd>{formatPrice(sale.sellingPrice - remaining)}</dd>
                    </div>
                    <div>
                      <dt>Reste à payer</dt>
                      <dd>{formatPrice(remaining)}</dd>
                    </div>
                  </>
                )}
              </dl>

              <Link to={`/voitures/${encodeURIComponent(reservation.car.id)}`}>
                Voir la fiche de la voiture
              </Link>
              {sale && canPay && (
                <Link className="admin-reservation-pay-link" to={`/admin/paiement?saleId=${encodeURIComponent(sale.id)}`}>
                  Payer
                </Link>
              )}
            </article>
            );
          })}
        </section>
      )}

      {!loading && !error && withoutPayment.length > 0 && (
        <section className="admin-reservations-check" aria-labelledby="sans-paiement-title">
          <h2 id="sans-paiement-title">À vérifier : {withoutPayment.length} réservation(s) confirmée(s) sans paiement</h2>
          <p>Aucun paiement n’est enregistré pour ces réservations : elles ne comptent pas comme des acomptes.</p>
          <ul>
            {withoutPayment.map((reservation) => (
              <li key={reservation.id}>
                <strong>{reservation.id}</strong> : {userName(reservation)}, {carName(reservation)}, réservée le {formatDate(reservation.reservationDate)}
              </li>
            ))}
          </ul>
        </section>
      )}
    </main>
  );
}
