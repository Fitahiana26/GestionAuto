import { type FormEvent, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import type { Car } from "../../types/Car";
import { getAdminCars, updateCarPower } from "../../services/adminCarService";
import { getApiErrorMessage } from "../../utils/errors";
import "./AdminCarListPage.css";

function carTitle(car: Car): string {
  return [car.brand?.libelle, car.nameCar, car.model].filter(Boolean).join(" ") || "Voiture";
}

function formatPrice(price: number | null): string {
  return price == null ? "Prix sur demande" : `${price.toLocaleString("fr-FR")} Ar`;
}

export default function AdminCarListPage() {
  const [cars, setCars] = useState<Car[]>([]);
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
                  <Link to={`/voitures/${encodeURIComponent(car.id)}`}>Voir la fiche détaillée</Link>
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
