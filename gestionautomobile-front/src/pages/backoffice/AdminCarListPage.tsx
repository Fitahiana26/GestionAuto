import { useEffect, useState, type FormEvent } from "react";
import axios from "axios";
import { Link } from "react-router-dom";
import type { AuthUser } from "../../types/Auth";
import type { Car } from "../../types/Car";
import {
  createReservationForClient,
  createSaleForClient,
  getAdminCars,
  getAdminClients,
} from "../../services/adminCarService";
import { getApiErrorMessage } from "../../utils/errors";
import "./AdminCarListPage.css";

type AdminAction = { carId: string; kind: "sale" | "reservation" };

function todayAsInputValue(): string {
  const today = new Date();
  const month = String(today.getMonth() + 1).padStart(2, "0");
  const day = String(today.getDate()).padStart(2, "0");
  return `${today.getFullYear()}-${month}-${day}`;
}

function carTitle(car: Car): string {
  return [car.brand?.libelle, car.nameCar, car.model].filter(Boolean).join(" ") || "Voiture";
}

function formatPrice(price: number | null): string {
  return price == null ? "Prix sur demande" : `${price.toLocaleString("fr-FR")} Ar`;
}

function formatClient(client: AuthUser): string {
  const name = [client.firstName, client.name].filter(Boolean).join(" ");
  return name ? `${name} — ${client.email}` : client.email;
}

function isAvailable(car: Car): boolean {
  return car.status?.libelle?.trim().toLocaleLowerCase("fr-FR") === "disponible";
}

export default function AdminCarListPage() {
  const [cars, setCars] = useState<Car[]>([]);
  const [clients, setClients] = useState<AuthUser[]>([]);
  const [loading, setLoading] = useState(true);
  const [pageError, setPageError] = useState("");
  const [activeAction, setActiveAction] = useState<AdminAction | null>(null);
  const [selectedClientId, setSelectedClientId] = useState("");
  const [dueDate, setDueDate] = useState(todayAsInputValue);
  const [submitting, setSubmitting] = useState(false);
  const [actionError, setActionError] = useState("");
  const [notice, setNotice] = useState("");

  useEffect(() => {
    let active = true;

    async function loadAdminData() {
      try {
        const [loadedCars, loadedClients] = await Promise.all([
          getAdminCars(),
          getAdminClients(),
        ]);
        if (active) {
          setCars(loadedCars);
          setClients(loadedClients);
        }
      } catch (error: unknown) {
        if (active) {
          setPageError(
            getApiErrorMessage(error, "Impossible de charger les voitures et les clients."),
          );
        }
      } finally {
        if (active) setLoading(false);
      }
    }

    void loadAdminData();
    return () => {
      active = false;
    };
  }, []);

  function openAction(carId: string, kind: AdminAction["kind"]) {
    setActiveAction({ carId, kind });
    setSelectedClientId("");
    setDueDate(todayAsInputValue());
    setActionError("");
    setNotice("");
  }

  async function submitAction(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!activeAction || !selectedClientId) return;

    setSubmitting(true);
    setActionError("");
    setNotice("");
    try {
      const car = cars.find((item) => item.id === activeAction.carId);
      if (!car) {
        setActionError("La voiture sélectionnée n’est plus disponible dans la liste.");
        return;
      }

      if (activeAction.kind === "sale") {
        await createSaleForClient(car.id, selectedClientId, dueDate);
        setNotice(`Vente enregistrée pour ${carTitle(car)}.`);
      } else {
        await createReservationForClient(car.id, selectedClientId);
        setNotice(`Réservation créée pour ${carTitle(car)}.`);
      }
      setActiveAction(null);
      setSelectedClientId("");
    } catch (error: unknown) {
      setActionError(
        axios.isAxiosError(error)
          ? getApiErrorMessage(error, "L’opération n’a pas pu être enregistrée.")
          : "Une erreur inattendue est survenue.",
      );
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <main className="admin-cars-page">
      <header className="admin-cars-header">
        <p className="admin-cars-eyebrow">Administration</p>
        <h1>Gestion des voitures</h1>
        <p>Consultez les fiches et créez une vente ou une réservation pour un client.</p>
        <Link to="/admin/dashboard">Retour au tableau de bord</Link>
      </header>

      {loading && <p role="status">Chargement des voitures…</p>}
      {pageError && <p className="admin-cars-error" role="alert">{pageError}</p>}
      {notice && <p className="admin-cars-success" role="status">{notice}</p>}
      {!loading && !pageError && cars.length === 0 && <p>Aucune voiture enregistrée.</p>}
      {!loading && !pageError && clients.length === 0 && (
        <p className="admin-cars-warning">Aucun compte client n’est disponible pour les opérations.</p>
      )}

      {!loading && !pageError && cars.length > 0 && (
        <section className="admin-cars-grid" aria-label="Liste des voitures">
          {cars.map((car) => {
            const available = isAvailable(car);
            const action = activeAction?.carId === car.id ? activeAction.kind : null;
            const details: [string, string][] = [
              ["Année", car.years?.toString() ?? "Non renseignée"],
              ["Kilométrage", car.mileage == null ? "Non renseigné" : `${car.mileage.toLocaleString("fr-FR")} km`],
              ["Catégorie", car.category?.libelle ?? "Non renseignée"],
              ["Carburant", car.fuelType?.libelle ?? "Non renseigné"],
              ["Couleur", car.color ?? "Non renseignée"],
              ["Consommation", car.consumption ?? "Non renseignée"],
              ["Statut", car.status?.libelle ?? "Non renseigné"],
            ];

            return (
              <article className="admin-car-card" key={car.id}>
                <p className="admin-car-category">{car.category?.libelle ?? "Voiture"}</p>
                <h2>{carTitle(car)}</h2>
                <p className="admin-car-price">{formatPrice(car.price)}</p>
                {car.description && <p>{car.description}</p>}
                <dl className="admin-car-details">
                  {details.map(([label, value]) => (
                    <div key={label}>
                      <dt>{label}</dt>
                      <dd>{value}</dd>
                    </div>
                  ))}
                </dl>

                <div className="admin-car-actions">
                  <Link to={`/voitures/${encodeURIComponent(car.id)}`}>Voir la fiche détaillée</Link>
                  <button
                    type="button"
                    disabled={!available || clients.length === 0 || submitting || car.price == null || car.price <= 0}
                    onClick={() => openAction(car.id, "sale")}
                  >
                    Vente
                  </button>
                  <button
                    type="button"
                    disabled={!available || clients.length === 0 || submitting}
                    onClick={() => openAction(car.id, "reservation")}
                  >
                    Réservation
                  </button>
                </div>

                {!available && (
                  <p className="admin-car-unavailable">
                    Les actions sont disponibles uniquement pour les voitures au statut « Disponible ».
                  </p>
                )}
                {available && (car.price == null || car.price <= 0) && (
                  <p className="admin-car-unavailable">Définissez un prix supérieur à zéro avant d’enregistrer une vente.</p>
                )}

                {action && (
                  <form className="admin-car-action-form" onSubmit={submitAction}>
                    <h3>{action === "sale" ? "Enregistrer une vente" : "Créer une réservation"}</h3>
                    <label htmlFor={`client-${car.id}`}>Client</label>
                    <select
                      id={`client-${car.id}`}
                      value={selectedClientId}
                      onChange={(event) => setSelectedClientId(event.target.value)}
                      required
                    >
                      <option value="" disabled>Choisir un client</option>
                      {clients.map((client) => (
                        <option key={client.id} value={client.id}>{formatClient(client)}</option>
                      ))}
                    </select>

                    {action === "sale" && (
                      <>
                        <label htmlFor={`due-date-${car.id}`}>Date d’échéance</label>
                        <input
                          id={`due-date-${car.id}`}
                          type="date"
                          min={todayAsInputValue()}
                          value={dueDate}
                          onChange={(event) => setDueDate(event.target.value)}
                          required
                        />
                        <p>Prix de vente : {formatPrice(car.price)}</p>
                      </>
                    )}

                    {actionError && <p className="admin-cars-error" role="alert">{actionError}</p>}
                    <div className="admin-car-actions">
                      <button type="submit" disabled={submitting || !selectedClientId}>
                        {submitting ? "Enregistrement…" : action === "sale" ? "Confirmer la vente" : "Confirmer la réservation"}
                      </button>
                      <button
                        type="button"
                        disabled={submitting}
                        onClick={() => {
                          setActiveAction(null);
                          setActionError("");
                        }}
                      >
                        Annuler
                      </button>
                    </div>
                  </form>
                )}
              </article>
            );
          })}
        </section>
      )}
    </main>
  );
}
