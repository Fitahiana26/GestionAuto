import { useEffect, useState, type FormEvent } from "react";
import axios from "axios";
import { Link } from "react-router-dom";
import DashboardLink from "../../components/DashboardLink";
import {
  createDirectClient,
  createReservationForClient,
  getAdminCars,
  getAdminClients,
} from "../../services/adminCarService";
import type { AdminReservationCreated, DirectClientData } from "../../services/adminCarService";
import type { AuthUser } from "../../types/Auth";
import type { Car } from "../../types/Car";
import { useAuth } from "../../hooks/useAuth";
import { getApiErrorMessage } from "../../utils/errors";
import "./AdminReservationFormPage.css";

/** Statuts de voiture qui ne se réservent plus : vendue (ST003) et archivée (ST007). */
const NON_RESERVABLE_STATUS_IDS = ["ST003", "ST007"];

function isReservableCar(car: Car): boolean {
  if (car.status?.id && NON_RESERVABLE_STATUS_IDS.includes(car.status.id)) return false;
  const label = car.status?.libelle?.trim().toLocaleLowerCase() ?? "";
  return !label.startsWith("vendu") && !label.startsWith("archiv");
}

function carName(car: Car): string {
  return [car.brand?.libelle, car.model].filter(Boolean).join(" ") || "Voiture";
}

function formatPrice(price: number | null): string {
  return price == null ? "Prix non renseigné" : `${price.toLocaleString("fr-FR")} Ar`;
}

function clientName(client: AuthUser): string {
  return [client.firstName, client.name].filter(Boolean).join(" ") || client.email || "Client";
}

function clientDetails(client: AuthUser): string {
  return [client.email, client.contact, client.cin ? `CIN ${client.cin}` : null].filter(Boolean).join(" · ");
}

function errorMessage(requestError: unknown, fallback: string): string {
  return axios.isAxiosError(requestError)
    ? getApiErrorMessage(requestError, fallback)
    : "Une erreur inattendue est survenue.";
}

type ClientMode = "existing" | "new";

const EMPTY_CLIENT: DirectClientData = { name: "", firstName: "", contact: "", cin: "", address: "", email: "" };

export default function AdminReservationFormPage() {
  const { can } = useAuth();
  const canCreateClient = can("UTILISATEURS_CREER");
  const canRecordDeposit = can("RESERVATIONS_CONSULTER") && can("VENTES_CREER") && can("PAIEMENTS_CREER");
  const [cars, setCars] = useState<Car[]>([]);
  const [clients, setClients] = useState<AuthUser[]>([]);
  const [selectedCarId, setSelectedCarId] = useState("");
  const [clientMode, setClientMode] = useState<ClientMode>("existing");
  const [selectedClientId, setSelectedClientId] = useState("");
  const [newClient, setNewClient] = useState<DirectClientData>(EMPTY_CLIENT);
  const [createdReservation, setCreatedReservation] = useState<AdminReservationCreated | null>(null);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [loadError, setLoadError] = useState("");
  const [submitError, setSubmitError] = useState("");
  const [notice, setNotice] = useState("");

  useEffect(() => {
    let active = true;

    async function loadOptions() {
      setLoading(true);
      setLoadError("");
      try {
        const [loadedCars, loadedClients] = await Promise.all([getAdminCars(), getAdminClients()]);
        if (active) {
          setCars(loadedCars.filter(isReservableCar));
          setClients(loadedClients);
          if (loadedClients.length === 0 && canCreateClient) setClientMode("new");
        }
      } catch (requestError: unknown) {
        if (active) setLoadError(errorMessage(requestError, "Impossible de charger les voitures et les clients."));
      } finally {
        if (active) setLoading(false);
      }
    }

    void loadOptions();
    return () => {
      active = false;
    };
  }, [canCreateClient]);

  function resetFeedback() {
    setCreatedReservation(null);
    setSubmitError("");
    setNotice("");
  }

  function updateNewClient(field: keyof DirectClientData, value: string) {
    setNewClient((current) => ({ ...current, [field]: value }));
    resetFeedback();
  }

  /** Enregistre le client direct puis le sélectionne : une nouvelle tentative ne le recrée pas. */
  async function registerNewClient(): Promise<string | null> {
    const payload: DirectClientData = {
      name: newClient.name.trim(),
      firstName: newClient.firstName?.trim() || undefined,
      contact: newClient.contact?.trim() || undefined,
      cin: newClient.cin?.trim() || undefined,
      address: newClient.address?.trim() || undefined,
      email: newClient.email?.trim() || undefined,
    };
    if (!payload.name) {
      setSubmitError("Le nom du client est obligatoire.");
      return null;
    }
    if (!payload.contact && !payload.cin) {
      setSubmitError("Indiquez au moins le téléphone ou le numéro de CIN du client.");
      return null;
    }

    const client = await createDirectClient(payload);
    setClients((current) => [...current, client]);
    setClientMode("existing");
    setSelectedClientId(client.id);
    setNewClient(EMPTY_CLIENT);
    setNotice(`Client ${clientName(client)} enregistré.`);
    return client.id;
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!selectedCarId) {
      setSubmitError("Choisissez une voiture.");
      return;
    }
    if (clientMode === "existing" && !selectedClientId) {
      setSubmitError("Choisissez un client.");
      return;
    }

    setSubmitting(true);
    resetFeedback();
    let clientId: string | null = selectedClientId;
    if (clientMode === "new") {
      try {
        clientId = await registerNewClient();
      } catch (requestError: unknown) {
        setSubmitError(errorMessage(requestError, "Impossible d’enregistrer le client."));
        clientId = null;
      }
      if (!clientId) {
        setSubmitting(false);
        return;
      }
    }

    try {
      const result = await createReservationForClient(selectedCarId, clientId);
      setCreatedReservation(result);
      setSelectedCarId("");
      setSelectedClientId("");
    } catch (requestError: unknown) {
      setSubmitError(errorMessage(requestError, "Impossible de créer la réservation."));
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
          <p>Choisissez la voiture, puis un client existant ou enregistrez le client venu à l’agence.</p>
        </div>
        <div className="admin-reservation-form-actions">
          <Link to="/admin/reservations/non-confirmees">Voir les réservations</Link>
          <DashboardLink label="Tableau de bord" />
        </div>
      </header>

      {loading && <p className="admin-reservation-form-status" role="status">Chargement des voitures et des clients…</p>}
      {loadError && <p className="admin-reservation-form-error" role="alert">{loadError}</p>}

      {!loading && !loadError && cars.length === 0 && (
        <p className="admin-reservation-form-notice">Aucune voiture ne peut être réservée pour le moment.</p>
      )}

      {!loading && !loadError && cars.length > 0 && (
        <form className="admin-reservation-form" onSubmit={handleSubmit}>
          <label htmlFor="reservation-car">Voiture</label>
          <select
            id="reservation-car"
            value={selectedCarId}
            onChange={(event) => {
              setSelectedCarId(event.target.value);
              resetFeedback();
            }}
            required
          >
            <option value="" disabled>Choisissez une voiture</option>
            {cars.map((car) => (
              <option key={car.id} value={car.id}>
                {carName(car)} — {formatPrice(car.price)}
                {car.status?.libelle ? ` (${car.status.libelle})` : ""}
              </option>
            ))}
          </select>

          <fieldset className="admin-reservation-form-mode">
            <legend>Client</legend>
            <label>
              <input
                type="radio"
                name="client-mode"
                value="existing"
                checked={clientMode === "existing"}
                onChange={() => {
                  setClientMode("existing");
                  resetFeedback();
                }}
                disabled={clients.length === 0}
              />
              Client déjà enregistré
            </label>
            {canCreateClient && <label>
              <input
                type="radio"
                name="client-mode"
                value="new"
                checked={clientMode === "new"}
                onChange={() => {
                  setClientMode("new");
                  resetFeedback();
                }}
              />
              Nouveau client (venu à l’agence)
            </label>}
          </fieldset>

          {clientMode === "existing" ? (
            <>
              <label htmlFor="reservation-client">Client existant</label>
              <select
                id="reservation-client"
                value={selectedClientId}
                onChange={(event) => {
                  setSelectedClientId(event.target.value);
                  resetFeedback();
                }}
                required
              >
                <option value="" disabled>Choisissez un client</option>
                {clients.map((client) => (
                  <option key={client.id} value={client.id}>
                    {clientName(client)}
                    {clientDetails(client) ? ` — ${clientDetails(client)}` : ""}
                  </option>
                ))}
              </select>
            </>
          ) : (
            <div className="admin-reservation-form-client">
              <label htmlFor="client-name">Nom *</label>
              <input
                id="client-name"
                value={newClient.name}
                onChange={(event) => updateNewClient("name", event.target.value)}
                maxLength={50}
                required
              />
              <label htmlFor="client-first-name">Prénom</label>
              <input
                id="client-first-name"
                value={newClient.firstName}
                onChange={(event) => updateNewClient("firstName", event.target.value)}
                maxLength={50}
              />
              <label htmlFor="client-contact">Téléphone</label>
              <input
                id="client-contact"
                type="tel"
                value={newClient.contact}
                onChange={(event) => updateNewClient("contact", event.target.value)}
                maxLength={50}
              />
              <label htmlFor="client-cin">Numéro de CIN</label>
              <input
                id="client-cin"
                value={newClient.cin}
                onChange={(event) => updateNewClient("cin", event.target.value)}
                maxLength={50}
              />
              <label htmlFor="client-address">Adresse</label>
              <input
                id="client-address"
                value={newClient.address}
                onChange={(event) => updateNewClient("address", event.target.value)}
                maxLength={255}
              />
              <label htmlFor="client-email">Email (facultatif)</label>
              <input
                id="client-email"
                type="email"
                value={newClient.email}
                onChange={(event) => updateNewClient("email", event.target.value)}
                maxLength={50}
              />
              <p className="admin-reservation-form-hint">
                Téléphone ou CIN obligatoire. Un client déjà enregistré avec le même CIN, email,
                ou nom et téléphone ne sera pas créé une deuxième fois.
              </p>
            </div>
          )}

          <button type="submit" disabled={submitting}>
            {submitting
              ? "Enregistrement…"
              : clientMode === "new"
                ? "Enregistrer le client et la réservation"
                : "Enregistrer la réservation"}
          </button>
        </form>
      )}

      {notice && <p className="admin-reservation-form-success" role="status">{notice}</p>}
      {submitError && <p className="admin-reservation-form-error" role="alert">{submitError}</p>}

      {createdReservation && (
        <div className="admin-reservation-form-success" role="status">
          <p>
            Réservation {createdReservation.id} créée. Statut : {createdReservation.statusLabel}.
          </p>
          {canRecordDeposit && <div className="admin-reservation-form-actions">
            <Link to={`/admin/ventes/nouvelle?reservationId=${encodeURIComponent(createdReservation.id)}`}>
              Le client verse l’acompte : créer la vente
            </Link>
          </div>}
        </div>
      )}
    </main>
  );
}
