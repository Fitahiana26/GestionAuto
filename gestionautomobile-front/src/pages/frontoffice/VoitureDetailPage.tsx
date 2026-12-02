import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import axios from "axios";
import { getCarMedias, getVoiture } from "../../services/carService";
import type { Car, CarMedia } from "../../types/Car";

function getErrorMessage(error: unknown, fallback: string): string {
  if (axios.isAxiosError<{ detail?: string; message?: string }>(error)) {
    const data = error.response?.data;
    return data?.detail ?? data?.message ?? fallback;
  }
  return fallback;
}

function formatPrice(price: number | null): string {
  return price == null ? "Prix sur demande" : `${price.toLocaleString("fr-FR")} Ar`;
}

function formatMileage(mileage: number | null): string {
  return mileage == null ? "Non renseigné" : `${mileage.toLocaleString("fr-FR")} km`;
}

function mediaUrl(url: string): string {
  return /^https?:\/\//i.test(url) || url.startsWith("/") ? url : `/${url}`;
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
  const photos = media.filter(
    (item): item is CarMedia & { url: string } => Boolean(item.url),
  );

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
                  src={mediaUrl(item.url)}
                  alt={title || "Photo de la voiture"}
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
