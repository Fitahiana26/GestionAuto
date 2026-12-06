import { useEffect, useState } from "react";
import type { FormEvent } from "react";
import axios from "axios";
import { Link, useSearchParams } from "react-router-dom";
import { api, hasSession, setSessionActive } from "../../services/apiClient";
import { getVoitures } from "../../services/carService";
import type { Car } from "../../types/Car";
import "./ReservationPage.css";

interface CurrentUser {
  role?: { libelle?: string | null } | null;
}

interface ReservationCreated {
  id: string;
  carId: string;
  statusId: string;
  statusLabel: string;
  reservationDate: string;
}

type AccessState = "checking" | "anonymous" | "not-client" | "ready" | "error";

function getErrorMessage(error: unknown, fallback: string): string {
  if (axios.isAxiosError<{ detail?: string; message?: string }>(error)) {
    const data = error.response?.data;
    return data?.detail ?? data?.message ?? fallback;
  }
  return fallback;
}

function carName(car: Car): string {
  return [car.brand?.libelle, car.nameCar, car.model].filter(Boolean).join(" ") || "Voiture";
}

function formatPrice(price: number | null): string {
  return price == null ? "Prix sur demande" : `${price.toLocaleString("fr-FR")} Ar`;
}

export default function ReservationPage() {
  const [searchParams] = useSearchParams();
  const [accessState, setAccessState] = useState<AccessState>(
    () => hasSession() ? "checking" : "anonymous",
  );
  const [authError, setAuthError] = useState("");
  const [authAttempt, setAuthAttempt] = useState(0);
  const [cars, setCars] = useState<Car[]>([]);
  const [carsLoading, setCarsLoading] = useState(true);
  const [carsError, setCarsError] = useState("");
  const [selectedCarId, setSelectedCarId] = useState(searchParams.get("carId") ?? "");
  const [reservation, setReservation] = useState<ReservationCreated | null>(null);
  const [submitError, setSubmitError] = useState("");
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    let active = true;

    async function verifyClient() {
      if (!hasSession()) {
        return;
      }

      try {
        const { data } = await api.get<CurrentUser>("/auth/me");
        if (!active) return;
        const role = data.role?.libelle?.trim().toUpperCase();
        setAccessState(role === "CLIENT" ? "ready" : "not-client");
      } catch (error: unknown) {
        if (!active) return;
        if (axios.isAxiosError(error) && error.response?.status === 401) {
          setSessionActive(false);
          setAccessState("anonymous");
        } else {
          setAuthError(getErrorMessage(error, "Impossible de vérifier votre connexion."));
          setAccessState("error");
        }
      }
    }

    void verifyClient();
    return () => {
      active = false;
    };
  }, [authAttempt]);

  useEffect(() => {
    if (accessState !== "ready") return;
    let active = true;

    async function loadCars() {
      try {
        const data = await getVoitures();
        if (!active) return;
        setCars(data);
        setSelectedCarId((current) => data.some((car) => car.id === current) ? current : "");
      } catch (error: unknown) {
        if (active) {
          setCarsError(getErrorMessage(error, "Impossible de charger les voitures."));
        }
      } finally {
        if (active) setCarsLoading(false);
      }
    }

    void loadCars();
    return () => {
      active = false;
    };
  }, [accessState]);

  async function submitReservation(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!selectedCarId) {
      setSubmitError("Choisissez une voiture avant de réserver.");
      return;
    }

    setSubmitting(true);
    setSubmitError("");
    setReservation(null);
    try {
      const { data } = await api.post<ReservationCreated>("/reservations", { carId: selectedCarId });
      setReservation(data);
    } catch (error: unknown) {
      if (axios.isAxiosError(error) && error.response?.status === 401) {
        setSessionActive(false);
        setAccessState("anonymous");
      } else if (axios.isAxiosError(error) && error.response?.status === 409) {
        setSubmitError(getErrorMessage(error,
          "Réservation impossible : la voiture est déjà vendue ou réservée, vous avez déjà une réservation en cours pour elle, ou vous avez atteint le maximum de 3 réservations en cours."));
      } else {
        setSubmitError(getErrorMessage(error, "La réservation n’a pas pu être créée."));
      }
    } finally {
      setSubmitting(false);
    }
  }

  const requestedCarId = searchParams.get("carId");
  const returnTo = requestedCarId
    ? `/reservation?carId=${encodeURIComponent(requestedCarId)}`
    : "/reservation";
  const loginUrl = `/login?redirect=${encodeURIComponent(returnTo)}`;
  const registerUrl = `/register?redirect=${encodeURIComponent(returnTo)}`;
  const selectedCar = cars.find((car) => car.id === selectedCarId);

  if (accessState === "checking") {
    return <main className="reservation-page"><p role="status">Vérification de la connexion…</p></main>;
  }

  if (accessState === "anonymous") {
    return (
      <main className="reservation-page">
        <section className="reservation-panel">
          <p className="reservation-eyebrow">Réservation</p>
          <h1>Connectez-vous pour réserver</h1>
          <p>La réservation est accessible aux clients connectés. Connectez-vous ou créez un compte client pour continuer.</p>
          <div className="reservation-actions">
            <Link className="reservation-primary-link" to={loginUrl}>Se connecter</Link>
            <Link className="reservation-secondary-link" to={registerUrl}>Créer un compte</Link>
          </div>
        </section>
      </main>
    );
  }

  if (accessState === "not-client") {
    return (
      <main className="reservation-page">
        <section className="reservation-panel">
          <p className="reservation-eyebrow">Réservation</p>
          <h1>Compte client requis</h1>
          <p>Seuls les comptes client peuvent créer une réservation.</p>
          <Link className="reservation-secondary-link" to="/home">Retour au catalogue</Link>
        </section>
      </main>
    );
  }

  if (accessState === "error") {
    return (
      <main className="reservation-page">
        <section className="reservation-panel">
          <p className="reservation-eyebrow">Réservation</p>
          <h1>Vérification impossible</h1>
          <p role="alert">{authError}</p>
          <button
            className="reservation-primary-link"
            type="button"
            onClick={() => {
              setAuthError("");
              setAccessState("checking");
              setAuthAttempt((attempt) => attempt + 1);
            }}
          >
            Réessayer
          </button>
        </section>
      </main>
    );
  }

  return (
    <main className="reservation-page">
      <section className="reservation-panel">
        <Link className="reservation-back-link" to="/home">← Retour au catalogue</Link>
        <p className="reservation-eyebrow">Réservation</p>
        <h1>Choisissez votre voiture</h1>
        <p>Votre demande sera enregistrée avec le statut « Non confirmé » jusqu’à sa validation.</p>

        {carsLoading && <p role="status">Chargement des voitures…</p>}
        {carsError && <p className="reservation-error" role="alert">{carsError}</p>}
        {!carsLoading && !carsError && cars.length === 0 && <p>Aucune voiture n’est disponible pour le moment.</p>}

        {!carsLoading && !carsError && cars.length > 0 && (
          <form className="reservation-form" onSubmit={submitReservation}>
            <label htmlFor="reservation-car">Voiture</label>
            <select
              id="reservation-car"
              value={selectedCarId}
              onChange={(event) => {
                setSelectedCarId(event.target.value);
                setSubmitError("");
                setReservation(null);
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

            {selectedCar && (
              <p className="reservation-selected">
                Voiture sélectionnée : <strong>{carName(selectedCar)}</strong>
              </p>
            )}

            {submitError && <p className="reservation-error" role="alert">{submitError}</p>}
            <button className="reservation-submit" type="submit" disabled={submitting || !selectedCarId}>
              {submitting ? "Enregistrement…" : "Confirmer la réservation"}
            </button>
          </form>
        )}

        {reservation && (
          <p className="reservation-success" role="status">
            Réservation créée avec succès. Statut : {reservation.statusLabel || "Non confirmé"}.
          </p>
        )}
      </section>
    </main>
  );
}
