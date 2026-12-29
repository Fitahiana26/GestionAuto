import { useEffect, useState } from "react";
import type { FormEvent } from "react";
import axios from "axios";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import { api } from "../../services/apiClient";
import { useAuth } from "../../hooks/useAuth";
import { getApiErrorMessage } from "../../utils/errors";
import { getVoitures } from "../../services/carService";
import type { Car } from "../../types/Car";
import { useCoverPhotos } from "../../hooks/useCoverPhotos";
import "./ReservationPage.css";
import ReservationPopup from "../../components/ReservationPopup";

interface ReservationCreated {
  id: string;
  carId: string;
  statusId: string;
  statusLabel: string;
  reservationDate: string;
}

type AccessState = "checking" | "anonymous" | "not-client" | "ready";

const getErrorMessage = getApiErrorMessage;

/** Statut « confirmée » (ST002) : le pop-up n'est pas affiché dans ce cas. */
const CONFIRMED_STATUS_ID = "ST002";

function carName(car: Car): string {
  return [car.brand?.libelle, car.model].filter(Boolean).join(" ") || "Voiture";
}

function formatPrice(price: number | null): string {
  return price == null ? "Prix sur demande" : `${price.toLocaleString("fr-FR")} Ar`;
}

export default function ReservationPage() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const covers = useCoverPhotos();
  const { user, role, loading: authLoading } = useAuth();
  // L'accès se déduit de la session (cookie HttpOnly vérifié par le serveur via /auth/me).
  const accessState: AccessState = authLoading
    ? "checking"
    : !user
      ? "anonymous"
      : role === "CLIENT"
        ? "ready"
        : "not-client";
  const [cars, setCars] = useState<Car[]>([]);
  const [carsLoading, setCarsLoading] = useState(true);
  const [carsError, setCarsError] = useState("");
  const [selectedCarId, setSelectedCarId] = useState(searchParams.get("carId") ?? "");
  const [reservation, setReservation] = useState<ReservationCreated | null>(null);
  const [submitError, setSubmitError] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [showPopup, setShowPopup] = useState(false);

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
    setShowPopup(false);
    try {
      const { data } = await api.post<ReservationCreated>("/reservations", { carId: selectedCarId });
      setReservation(data);

      // Pop-up affiché uniquement si la réservation n'est pas encore confirmée.
      if (data.statusId !== CONFIRMED_STATUS_ID) {
        setShowPopup(true);
      } else {
        navigate("/home");
      }
    } catch (error: unknown) {
      // Un 401 est géré globalement (apiClient) : la session repasse en anonyme.
      if (!(axios.isAxiosError(error) && error.response?.status === 401)) {
        setSubmitError(getErrorMessage(error, "La réservation n’a pas pu être créée."));
      }
    } finally {
      setSubmitting(false);
    }
  }

  /** Fermeture du pop-up : retour à la page d'accueil. */
  function closePopup() {
    setShowPopup(false);
    navigate("/home");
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
              <div className="reservation-selected">
                {covers[selectedCar.id] && <img src={covers[selectedCar.id]} alt="" referrerPolicy="no-referrer" />}
                <p>
                  Voiture sélectionnée : <strong>{carName(selectedCar)}</strong>
                  <span className="reservation-selected-price">{formatPrice(selectedCar.price)}</span>
                </p>
              </div>
            )}

            {submitError && <p className="reservation-error" role="alert">{submitError}</p>}
            <button className="reservation-submit" type="submit" disabled={submitting || !selectedCarId || reservation !== null}>
              {submitting ? "Enregistrement…" : "Confirmer la réservation"}
            </button>
          </form>
        )}
      </section>

      <ReservationPopup
        open={showPopup}
        onClose={closePopup}
        reservationRef={reservation?.id}
      />
    </main>
  );
}