import { useEffect, useState, type FormEvent } from "react";
import axios from "axios";
import { Link } from "react-router-dom";
import { createReservationForClient, getAdminCars, getAdminClients } from "../../services/adminCarService";
import type { AdminReservationCreated } from "../../services/adminCarService";
import type { AuthUser } from "../../types/Auth";
import type { Car } from "../../types/Car";
import { getApiErrorMessage } from "../../utils/errors";
import "./AdminReservationFormPage.css";

function isAvailableCar(car: Car): boolean {
  return car.status?.libelle?.trim().toLocaleLowerCase() === "disponible";
}

function carName(car: Car): string {
  return [car.brand?.libelle, car.nameCar, car.model].filter(Boolean).join(" ") || "Voiture";
}

function formatPrice(price: number | null): string {
  return price == null ? "Prix non renseigné" : `${price.toLocaleString("fr-FR")} Ar`;
}

function clientName(client: AuthUser): string {
  return [client.firstName, client.name].filter(Boolean).join(" ") || client.email;
}

export default function AdminReservationFormPage() {
  const [cars, setCars] = useState<Car[]>([]);
  const [clients, setClients] = useState<AuthUser[]>([]);
  const [selectedCarId, setSelectedCarId] = useState("");
  const [selectedClientId, setSelectedClientId] = useState("");
  const [createdReservation, setCreatedReservation] = useState<AdminReservationCreated | null>(null);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;

    async function loadOptions() {
      setLoading(true);
      setError("");
      try {
        const [loadedCars, loadedClients] = await Promise.all([getAdminCars(), getAdminClients()]);
        if (active) {
          setCars(loadedCars.filter(isAvailableCar));
          setClients(loadedClients);
        }
      } catch (requestError: unknown) {
        if (active) {
          setError(
            axios.isAxiosError(requestError)
              ? getApiErrorMessage(requestError, "Impossible de charger les voitures et les clients.")
              : "Une erreur inattendue est survenue pendant le chargement.",
          );
        }
      } finally {
        if (active) setLoading(false);
      }
    }

    void loadOptions();
    return () => {
      active = false;
    };
  }, []);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!selectedCarId || !selectedClientId) {
      setError("Choisissez une voiture et un client.");
      return;
    }

    setSubmitting(true);
    setError("");
    setCreatedReservation(null);
    try {
      const result = await createReservationForClient(selectedCarId, selectedClientId);
      setCreatedReservation(result);
      setSelectedCarId("");
      setSelectedClientId("");
    } catch (requestError: unknown) {
      setError(
        axios.isAxiosError(requestError)
          ? getApiErrorMessage(requestError, "Impossible de créer la réservation.")
          : "Une erreur inattendue est survenue pendant la création de la réservation.",
      );
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <main className="admin-reservation-form-page">
      <header className="admin-reservation-form-header">
        <div>
          <p className="admin-reservation-form-eyebrow">Administration</p>
          <h1>Créer une réservation</h1>
          <p>Sélectionnez une voiture disponible et le client concerné.</p>
        </div>
        <div className="admin-reservation-form-actions">
          <Link to="/admin/reservations/non-confirmees">Voir les réservations</Link>
          <Link to="/admin/dashboard">Tableau de bord</Link>
        </div>
      </header>

      {loading && <p className="admin-reservation-form-status" role="status">Chargement des voitures et des clients…</p>}
      {error && <p className="admin-reservation-form-error" role="alert">{error}</p>}

      {!loading && !error && (
        <>
          {cars.length === 0 && (
            <p className="admin-reservation-form-notice">Aucune voiture au statut « Disponible ».</p>
          )}
          {clients.length === 0 && (
            <p className="admin-reservation-form-notice">Aucun compte client n’est disponible.</p>
          )}
          {cars.length > 0 && clients.length > 0 && (
            <form className="admin-reservation-form" onSubmit={handleSubmit}>
              <label htmlFor="reservation-car">Voiture disponible</label>
              <select
                id="reservation-car"
                value={selectedCarId}
                onChange={(event) => {
                  setSelectedCarId(event.target.value);
                  setCreatedReservation(null);
                  setError("");
                }}
                required
              >
                <option value="" disabled>Choisissez une voiture</option>
                {cars.map((car) => (
                  <option key={car.id} value={car.id}>
                    {carName(car)} — {formatPrice(car.price)}
                  </option>
                ))}
              </select>

              <label htmlFor="reservation-client">Client</label>
              <select
                id="reservation-client"
                value={selectedClientId}
                onChange={(event) => {
                  setSelectedClientId(event.target.value);
                  setCreatedReservation(null);
                  setError("");
                }}
                required
              >
                <option value="" disabled>Choisissez un client</option>
                {clients.map((client) => (
                  <option key={client.id} value={client.id}>
                    {clientName(client)} — {client.email}
                  </option>
                ))}
              </select>

              <button type="submit" disabled={submitting}>
                {submitting ? "Enregistrement…" : "Enregistrer la réservation"}
              </button>
            </form>
          )}
        </>
      )}

      {createdReservation && (
        <p className="admin-reservation-form-success" role="status">
          Réservation {createdReservation.id} créée. Statut : {createdReservation.statusLabel}.
        </p>
      )}
    </main>
  );
}
