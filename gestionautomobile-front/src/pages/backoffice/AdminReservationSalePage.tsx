import { useEffect, useState, type FormEvent } from "react";
import axios from "axios";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import type { Reservation } from "../../types/Reservation";
import { createSaleForReservation, getReservation } from "../../services/saleService";
import { getApiErrorMessage } from "../../utils/errors";
import "./AdminReservationSalePage.css";

function dateAfterDays(days: number): string {
  const date = new Date();
  date.setDate(date.getDate() + days);
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  return `${date.getFullYear()}-${month}-${day}`;
}

function carName(reservation: Reservation): string {
  return [
    reservation.car.brand?.libelle,
    reservation.car.nameCar,
    reservation.car.model,
  ].filter(Boolean).join(" ") || "Voiture";
}

export default function AdminReservationSalePage() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const reservationId = searchParams.get("reservationId") ?? "";
  const [reservation, setReservation] = useState<Reservation | null>(null);
  const [sellingPrice, setSellingPrice] = useState("");
  const [dueDate, setDueDate] = useState(() => dateAfterDays(30));
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;

    async function loadReservation() {
      if (!reservationId) {
        setError("Identifiant de réservation manquant.");
        setLoading(false);
        return;
      }

      try {
        const data = await getReservation(reservationId);
        if (active) {
          setReservation(data);
          setSellingPrice(data.car.price == null ? "" : String(data.car.price));
        }
      } catch (requestError: unknown) {
        if (active) {
          setError(
            axios.isAxiosError(requestError)
              ? getApiErrorMessage(requestError, "Impossible de charger la réservation.")
              : "Une erreur inattendue est survenue pendant le chargement.",
          );
        }
      } finally {
        if (active) setLoading(false);
      }
    }

    void loadReservation();
    return () => {
      active = false;
    };
  }, [reservationId]);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!reservation) return;

    const price = Number(sellingPrice);
    if (!Number.isFinite(price) || price <= 0) {
      setError("Le prix de vente doit être supérieur à zéro.");
      return;
    }

    setSubmitting(true);
    setError("");
    try {
      const sale = await createSaleForReservation(reservation, dueDate, price);
      navigate(
        `/admin/paiement?saleId=${encodeURIComponent(sale.id)}&reservationId=${encodeURIComponent(reservation.id)}`,
      );
    } catch (requestError: unknown) {
      setError(
        axios.isAxiosError(requestError)
          ? getApiErrorMessage(requestError, "Impossible de créer la vente.")
          : "Une erreur inattendue est survenue pendant la création de la vente.",
      );
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <main className="admin-reservation-sale-page">
      <header>
        <p className="admin-reservation-sale-eyebrow">Administration · Vente</p>
        <h1>Créer une vente</h1>
        <p>Vérifiez le prix puis passez à l’enregistrement de l’acompte.</p>
        <Link to="/admin/reservations/non-confirmees">Retour aux réservations</Link>
      </header>

      {loading && <p role="status">Chargement de la réservation…</p>}
      {error && <p className="admin-reservation-sale-error" role="alert">{error}</p>}

      {reservation?.expired && !loading && (
        <p className="admin-reservation-sale-error" role="alert">
          Cette réservation a expiré : elle ne peut plus être confirmée ni donner lieu à une vente.
        </p>
      )}

      {reservation && !reservation.expired && !loading && (
        <form className="admin-reservation-sale-form" onSubmit={handleSubmit}>
          <div className="admin-reservation-sale-summary">
            <h2>{carName(reservation)}</h2>
            <p>
              Client : {[reservation.user.firstName, reservation.user.name].filter(Boolean).join(" ") || reservation.user.email}
            </p>
            <p>{reservation.user.email}</p>
          </div>

          <label htmlFor="sale-price">Prix de vente (Ar)</label>
          <input
            id="sale-price"
            type="number"
            min="0.01"
            step="0.01"
            value={sellingPrice}
            onChange={(event) => setSellingPrice(event.target.value)}
            required
          />

          <label htmlFor="sale-due-date">Date limite du paiement</label>
          <input
            id="sale-due-date"
            type="date"
            min={dateAfterDays(0)}
            value={dueDate}
            onChange={(event) => setDueDate(event.target.value)}
            required
          />

          <button type="submit" disabled={submitting}>
            {submitting ? "Création de la vente…" : "Continuer vers le paiement"}
          </button>
        </form>
      )}
    </main>
  );
}
