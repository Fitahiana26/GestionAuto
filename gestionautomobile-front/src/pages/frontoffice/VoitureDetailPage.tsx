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
    return <main className="mx-auto max-w-[1400px] px-6 py-20 lg:px-10"><p role="status" className="text-muted">Chargement de la fiche…</p></main>;
  }

  if (error || !car) {
    return (
      <main className="mx-auto max-w-[1400px] px-6 py-20 lg:px-10">
        <p role="alert" className="text-red-700">{error || "Voiture introuvable."}</p>
        <Link to="/voitures" className="mt-6 inline-block text-[12px] font-semibold uppercase tracking-[0.18em] text-brand">← Retour à la liste des voitures</Link>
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
    <main className="mx-auto max-w-[1400px] px-6 pb-24 pt-10 lg:px-10">
      <Link className="text-[12px] font-semibold uppercase tracking-[0.18em] text-brand hover:text-navy" to="/voitures">← Retour à la liste</Link>
      <article className="mt-8 grid gap-10 lg:grid-cols-[1.25fr_0.75fr] lg:gap-16">
        <section className="min-w-0" aria-label="Photos de la voiture">
          {photos.length > 0 ? (
            <div className="grid gap-4 sm:grid-cols-2">
              {photos.map((item, index) => (
                <img
                  key={item.id}
                  src={item.src}
                  alt={title || "Photo de la voiture"}
                  referrerPolicy="no-referrer"
                  loading="lazy"
                  className={`w-full bg-[#eef2fa] object-cover ${index === 0 ? "aspect-[16/10] sm:col-span-2" : "aspect-[4/3]"}`}
                />
              ))}
            </div>
          ) : (
            <div className="grid aspect-[16/10] place-items-center bg-gradient-to-br from-[#eef2fa] to-[#dfe6f3] text-muted">
              Aucune photo disponible
            </div>
          )}
        </section>
        <section className="lg:sticky lg:top-28 lg:self-start">
          <p className="mb-4 text-[12px] font-semibold uppercase tracking-[0.28em] text-gold">{car.category?.libelle ?? "Voiture"}</p>
          <h1 className="text-4xl font-light leading-tight tracking-tight text-navy lg:text-5xl">{title || "Détail de la voiture"}</h1>
          <p className="mt-6 text-3xl font-light text-ink">{formatPrice(car.price)}</p>
          {car.description && <p className="mt-6 leading-relaxed text-muted">{car.description}</p>}
          {mediaError && <p role="alert" className="mt-4 text-red-700">{mediaError}</p>}
          <dl className="mt-10 divide-y divide-line border-y border-line">
            {details.map(([label, value]) => (
              <div key={label} className="flex justify-between gap-6 py-4 text-sm">
                <dt className="uppercase tracking-[0.14em] text-muted">{label}</dt>
                <dd className="text-right font-medium text-navy">{value}</dd>
              </div>
            ))}
          </dl>
          <Link
            to={`/reservation?carId=${encodeURIComponent(car.id)}`}
            className="mt-10 block bg-navy px-8 py-4 text-center text-[12px] font-semibold uppercase tracking-[0.18em] text-white transition-colors hover:bg-brand"
          >
            Réserver cette voiture
          </Link>
        </section>
      </article>
    </main>
  );
}
