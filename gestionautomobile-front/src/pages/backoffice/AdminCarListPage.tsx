import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import DashboardLink from "../../components/DashboardLink";
import type { Car, CarMedia } from "../../types/Car";
import { getAdminCars } from "../../services/adminCarService";
import { getApiErrorMessage } from "../../utils/errors";
import { useAuth } from "../../hooks/useAuth";
import CarPhotoManager from "../../components/CarPhotoManager";
import "./AdminCarListPage.css";

/** Média tel que renvoyé par GET /api/car-medias (la voiture est incluse dans chaque média). */
interface CarMediaWithCar {
  id: string;
  url: string;
  car?: { id: string } | null;
}

interface PhotoItem {
  id: string;
  src: string;
}

function carTitle(car: Car): string {
  return [car.brand?.libelle,  car.model].filter(Boolean).join(" ") || "Voiture";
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

/** Charge tous les médias en une seule requête et les regroupe par voiture. */
async function loadPhotosByCar(): Promise<Record<string, PhotoItem[]>> {
  const response = await fetch("/api/car-medias");
  if (!response.ok) throw new Error("Photos indisponibles.");
  const medias: CarMediaWithCar[] = await response.json();

  const grouped: Record<string, PhotoItem[]> = {};
  for (const media of medias) {
    const carId = media.car?.id;
    const src = media.url ? mediaUrl(media.url) : null;
    if (!carId || !src) continue;
    (grouped[carId] ??= []).push({ id: media.id, src });
  }
  return grouped;
}

export default function AdminCarListPage() {
  const { can } = useAuth();
  const canManagePhotos = can("VEHICULES_CREER") || can("VEHICULES_MODIFIER") || can("VEHICULES_SUPPRIMER");
  const [cars, setCars] = useState<Car[]>([]);
  const [photosByCar, setPhotosByCar] = useState<Record<string, PhotoItem[]>>({});
  const [managingId, setManagingId] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [pageError, setPageError] = useState("");
  //const [powerValues, setPowerValues] = useState<Record<string, string>>({});
  //const [savingPowerId, setSavingPowerId] = useState<string | null>(null);
  //const [powerMessage, setPowerMessage] = useState("");
  //const [powerError, setPowerError] = useState("");

  {/*//}async function savePower(event: FormEvent<HTMLFormElement>, car: Car) {
    //event.preventDefault();
    setPowerError("");
    setPowerMessage("");
    //const [savingPowerId, setSavingPowerId] = useState<string | null>(null);
    //setSavingPowerId(car.id);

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
} */}

  function addPhotos(carId: string, created: CarMedia[]) {
    const items = created.flatMap((media) => {
      const src = media.url ? mediaUrl(media.url) : null;
      return src ? [{ id: media.id, src }] : [];
    });
    setPhotosByCar((current) => ({ ...current, [carId]: [...(current[carId] ?? []), ...items] }));
  }

  function removePhoto(carId: string, mediaId: string) {
    setPhotosByCar((current) => ({
      ...current,
      [carId]: (current[carId] ?? []).filter((item) => item.id !== mediaId),
    }));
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
        const loaded = await loadPhotosByCar();
        if (active) setPhotosByCar(loaded);
      } catch {
        if (active) setPhotosByCar({});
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
        {can("VEHICULES_CREER") && <><Link to="/admin/voitures/nouvelle">Ajouter une voiture</Link>{" · "}</>}
        <DashboardLink />
      </header>

      {loading && <p role="status">Chargement des voitures…</p>}
      {pageError && <p className="admin-cars-error" role="alert">{pageError}</p>}
      {/* {powerError && <p className="admin-cars-error" role="alert">{powerError}</p>} */}
      {!loading && !pageError && cars.length === 0 && <p>Aucune voiture enregistrée.</p>}

      {!loading && !pageError && cars.length > 0 && (
        <section className="admin-cars-grid" aria-label="Liste des voitures">
          {cars.map((car) => {
            const photos = photosByCar[car.id] ?? [];
            const cover = photos[0]?.src;
            const managing = managingId === car.id;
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

                {/*<form className="admin-car-action-form" onSubmit={(event) => void savePower(event, car)}>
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
                </form>*/}

                <div className="admin-car-actions">
                  <Link to={`/admin/voitures/${encodeURIComponent(car.id)}`}>Voir la fiche détaillée</Link>
                  {canManagePhotos && (
                    <>
                      {" · "}
                      <button type="button" onClick={() => setManagingId(managing ? null : car.id)}>
                        {managing ? "Fermer les photos" : `Gérer les photos (${photos.length})`}
                      </button>
                    </>
                  )}
                </div>

                {managing && (
                  <CarPhotoManager
                    carId={car.id}
                    photos={photos}
                    onUploaded={(created) => addPhotos(car.id, created)}
                    onDeleted={(mediaId) => removePhoto(car.id, mediaId)}
                  />
                )}
              </article>
            );
          })}
        </section>
      )}
     {/* {powerMessage && <p className="admin-cars-success" role="status">{powerMessage}</p>}*/}
    </main>
  );
}