import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { getCarMedias, getVoiture } from "../../services/carService";
import type { Car, CarMedia } from "../../types/Car";
import { getApiErrorMessage } from "../../utils/errors";

const getErrorMessage = getApiErrorMessage;

function formatPrice(price: number | null): string {
  return price == null ? "Prix sur demande" : `${price.toLocaleString("fr-FR")} Ar`;
}

function formatMileage(mileage: number | null): string {
  return mileage == null ? "Non renseigné" : `${mileage.toLocaleString("fr-FR")} km`;
}

/**
 * URL d'image sûre, ou null si elle doit être ignorée :
 * - chemins du site (« /images/a.jpg » ou « images/a.jpg ») acceptés ;
 * - liens externes acceptés seulement en https ;
 * - « //hote » (protocole relatif) et tout autre schéma (javascript:, data:, http:) refusés.
 */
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

export default function VoitureDetailPage() {
  const { id } = useParams<{ id: string }>();
  const [car, setCar] = useState<Car | null>(null);
  const [media, setMedia] = useState<CarMedia[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [mediaError, setMediaError] = useState("");

  useEffect(() => {
    let active = true;

    async function loadCar() {
      if (!id) {
        setCar(null);
        setMedia([]);
        setError("Identifiant de voiture manquant.");
        setLoading(false);
        return;
      }

      try {
        setLoading(true);
        setError("");
        setMediaError("");
        setCar(null);
        setMedia([]);
        const carResult = await getVoiture(id);
        if (active) {
          setCar(carResult);
        }
        try {
          const mediaResult = await getCarMedias(id);
          if (active) {
            setMedia(mediaResult);
          }
        } catch (mediaRequestError: unknown) {
          if (active) {
            setMediaError(getErrorMessage(
              mediaRequestError,
              "Les détails sont disponibles, mais les photos n’ont pas pu être chargées.",
            ));
          }
        }
      } catch (carRequestError: unknown) {
        if (active) {
          setError(getErrorMessage(carRequestError, "Impossible de charger cette voiture."));
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    }

    void loadCar();
    return () => {
      active = false;
    };
  }, [id]);

  if (loading) {
    return <main className="car-detail-page"><p role="status">Chargement de la fiche…</p></main>;
  }

  if (error || !car) {
    return (
      <main className="car-detail-page">
        <p role="alert">{error || "Voiture introuvable."}</p>
        <Link to="/voitures">Retour à la liste des voitures</Link>
      </main>
    );
  }

  const title = [car.brand?.libelle, car.nameCar, car.model].filter(Boolean).join(" ");
  const detailRows: [string, string | null | undefined][] = [
    ["Année", car.years?.toString()],
    ["Puissance", car.puissance],
    ["Kilométrage", formatMileage(car.mileage)],
    ["Catégorie", car.category?.libelle],
    ["Carburant", car.fuelType?.libelle],
    ["Couleur", car.color],
    ["Consommation", car.consumption],
    ["Disponibilité", car.status?.libelle],
  ];
  const details = detailRows.filter(
    (detail): detail is [string, string] => typeof detail[1] === "string" && detail[1].length > 0,
  );
  const photos = media.flatMap((item) => {
    const src = item.url ? mediaUrl(item.url) : null;
    return src ? [{ id: item.id, src }] : [];
  });

  return (
    <main className="car-detail-page">
      <Link className="car-back-link" to="/voitures">← Retour à la liste</Link>
      <article className="car-detail">
        <section className="car-detail__gallery" aria-label="Photos de la voiture">
          {photos.length > 0 ? (
            <div className="car-photo-grid">
              {photos.map((item) => (
                <img
                  key={item.id}
                  src={item.src}
                  alt={title || "Photo de la voiture"}
                  referrerPolicy="no-referrer"
                  loading="lazy"
                />
              ))}
            </div>
          ) : (
            <div className="car-photo-placeholder">Aucune photo disponible</div>
          )}
        </section>
        <section className="car-detail__content">
          <p className="car-list-eyebrow">{car.category?.libelle ?? "Voiture"}</p>
          <h1>{title || "Détail de la voiture"}</h1>
          <p className="car-detail__price">{formatPrice(car.price)}</p>
          {car.description && <p className="car-detail__description">{car.description}</p>}
          {mediaError && <p role="alert">{mediaError}</p>}
          <dl className="car-detail__specs">
            {details.map(([label, value]) => (
              <div key={label}>
                <dt>{label}</dt>
                <dd>{value}</dd>
              </div>
            ))}
          </dl>
        </section>
      </article>
    </main>
  );
}
