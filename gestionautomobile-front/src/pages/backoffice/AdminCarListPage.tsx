import { type FormEvent, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import type { Car } from "../../types/Car";
import { getAdminCars, updateCarPower } from "../../services/adminCarService";
import { getApiErrorMessage } from "../../utils/errors";
import "./AdminCarListPage.css";

/** Média tel que renvoyé par GET /api/car-medias (la voiture est incluse dans chaque média). */
interface CarMediaWithCar {
  id: string;
  url: string;
  car?: { id: string } | null;
}

function carTitle(car: Car): string {
  return [car.brand?.libelle, car.nameCar, car.model].filter(Boolean).join(" ") || "Voiture";
}

function formatPrice(price: number | null): string {
  return price == null ? "Prix sur demande" : `${price.toLocaleString("fr-FR")} Ar`;
}

/** URL d'image sûre : chemins du site ou liens https uniquement, sinon null. */
function mediaUrl(url: string): string | null {
  const value = url.trim();
  if (value.startsWith("//") || value.includes("\\")) return null;
  if (/^[a-z][a-z0-9+.-]*:/i.test(value)) {
    try {
      const parsed = new URL(value);
      return parsed.protocol === "https:" ? parsed.href : null;
    } catch {
      return null;
    }
  }
  return value.startsWith("/") ? value : `/${value}`;
}

/** Charge tous les médias en une seule requête et garde la première photo de chaque voiture. */
async function loadCoverPhotos(): Promise<Record<string, string>> {
  const response = await fetch("/api/car-medias");
  if (!response.ok) throw new Error("Photos indisponibles.");
  const medias: CarMediaWithCar[] = await response.json();

  const covers: Record<string, string> = {};
  for (const media of medias) {
    const carId = media.car?.id;
    const src = media.url ? mediaUrl(media.url) : null;
    if (carId && src && !(carId in covers)) covers[carId] = src;
  }
  return covers;
}

export default function AdminCarListPage() {
  const [cars, setCars] = useState<Car[]>([]);
  const [covers, setCovers] = useState<Record<string, string>>({});
  const [loading, setLoading] = useState(true);
  const [pageError, setPageError] = useState("");
  const [powerValues, setPowerValues] = useState<Record<string, string>>({});
  const [savingPowerId, setSavingPowerId] = useState<string | null>(null);
  const [powerMessage, setPowerMessage] = useState("");
  const [powerError, setPowerError] = useState("");

  async function savePower(event: FormEvent<HTMLFormElement>, car: Car) {
    event.preventDefault();
    setPowerError("");
    setPowerMessage("");
    setSavingPowerId(car.id);

    try {
      const updatedCar = await updateCarPower(car.id, powerValues[car.id] ?? car.puissance ?? "");
      setCars((current) => current.map((item) => item.id === car.id ? updatedCar : item));
      setPowerValues((current) => ({ ...current, [car.id]: updatedCar.puissance ?? "" }));
      setPowerMessage(`Puissance de ${carTitle(car)} mise à jour.`);
    } catch (error: unknown) {
      setPowerError(getApiErrorMessage(error, "Impossible de mettre à jour la puissance."));
    } finally {
      setSavingPowerId(null);
    }
  }

  useEffect(() => {
    let active = true;

    async function loadCars() {
      try {
        const loadedCars = await getAdminCars();
        if (active) setCars(loadedCars);
      } catch (error: unknown) {
        if (active) {
          setPageError(getApiErrorMessage(error, "Impossible de charger les voitures."));
        }
      } finally {
        if (active) setLoading(false);
      }

      // Les photos ne bloquent pas la liste : en cas d'échec, les cartes affichent un emplacement vide.
      try {
        const loadedCovers = await loadCoverPhotos();
        if (active) setCovers(loadedCovers);
      } catch {
        if (active) setCovers({});
      }
    }

    void loadCars();
    return () => {
      active = false;
    };
  }, []);

  return (
    <main className="admin-cars-page">
      <header className="admin-cars-header">
        <p className="admin-cars-eyebrow">Administration</p>
        <h1>Liste des voitures</h1>
        <p>Consultez les voitures enregistrées et ouvrez leur fiche détaillée.</p>
        <Link to="/admin/voitures/nouvelle">Ajouter une voiture</Link>{" · "}
        <Link to="/admin/dashboard">Retour au tableau de bord</Link>
      </header>

      {loading && <p role="status">Chargement des voitures…</p>}
      {pageError && <p className="admin-cars-error" role="alert">{pageError}</p>}
      {powerError && <p className="admin-cars-error" role="alert">{powerError}</p>}
      {!loading && !pageError && cars.length === 0 && <p>Aucune voiture enregistrée.</p>}

      {!loading && !pageError && cars.length > 0 && (
        <section className="admin-cars-grid" aria-label="Liste des voitures">
          {cars.map((car) => {
            const cover = covers[car.id];
            const details: [string, string][] = [
              ["Année", car.years?.toString() ?? "Non renseignée"],
              ["Puissance", car.puissance ?? "Non renseignée"],
              ["Kilométrage", car.mileage == null ? "Non renseigné" : `${car.mileage.toLocaleString("fr-FR")} km`],
              ["Catégorie", car.category?.libelle ?? "Non renseignée"],
              ["Carburant", car.fuelType?.libelle ?? "Non renseigné"],
              ["Couleur", car.color ?? "Non renseignée"],
              ["Consommation", car.consumption ?? "Non renseignée"],
              ["Statut", car.status?.libelle ?? "Non renseigné"],
            ];

            return (
              <article className="admin-car-card" key={car.id}>
                {cover ? (
                  <img
                    className="admin-car-photo"
                    src={cover}
                    alt={carTitle(car)}
                    loading="lazy"
                    referrerPolicy="no-referrer"
                  />
                ) : (
                  <div className="admin-car-photo admin-car-photo-empty">Aucune photo</div>
                )}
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

                <form className="admin-car-action-form" onSubmit={(event) => void savePower(event, car)}>
                  <label htmlFor={`car-power-${car.id}`}>Puissance</label>
                  <input
                    id={`car-power-${car.id}`}
                    maxLength={50}
                    onChange={(event) => setPowerValues((current) => ({
                      ...current,
                      [car.id]: event.target.value,
                    }))}
                    placeholder="Ex. 110 ch ou 81 kW"
                    value={powerValues[car.id] ?? car.puissance ?? ""}
                  />
                  <button disabled={savingPowerId === car.id} type="submit">
                    {savingPowerId === car.id ? "Enregistrement…" : "Enregistrer la puissance"}
                  </button>
                </form>

                <div className="admin-car-actions">
                  <Link to={`/admin/voitures/${encodeURIComponent(car.id)}`}>Voir la fiche détaillée</Link>
                </div>
              </article>
            );
          })}
        </section>
      )}
      {powerMessage && <p className="admin-cars-success" role="status">{powerMessage}</p>}
    </main>
  );
}