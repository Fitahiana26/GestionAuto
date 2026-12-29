import { useEffect, useRef, useState } from "react";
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

/** Étapes réelles d'une réservation, de la demande au paiement du solde. */
const RESERVATION_STEPS = [
  { title: "Réservez en ligne", text: "Votre demande est enregistrée avec le statut « Non confirmé »." },
  { title: "Confirmez avec notre équipe", text: "Contactez-nous pour valider votre réservation et préparer la vente." },
  { title: "Versez l’acompte", text: "La vente est créée à l’enregistrement de l’acompte. Le solde se règle avant la date convenue." },
];

export default function VoitureDetailPage() {
  const { id } = useParams<{ id: string }>();
  const [car, setCar] = useState<Car | null>(null);
  const [media, setMedia] = useState<CarMedia[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [mediaError, setMediaError] = useState("");
  const [photoIndex, setPhotoIndex] = useState(0);
  const viewerRef = useRef<HTMLDialogElement>(null);

  useEffect(() => {
    let active = true;

    async function loadCar() {
      if (!id) {
        setCar(null);
        setMedia([]);
        setPhotoIndex(0);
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
        setPhotoIndex(0);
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
    return <main className="fo-wrap py-20"><p role="status" className="text-muted">Chargement de la fiche…</p></main>;
  }

  if (error || !car) {
    return (
      <main className="fo-wrap py-20">
        <p role="alert" className="fo-error">{error || "Voiture introuvable."}</p>
        <Link to="/voitures" className="fo-link mt-6 inline-block">← Retour à la liste des voitures</Link>
      </main>
    );
  }

  const title = [car.brand?.libelle, car.model].filter(Boolean).join(" ");
  const detailRows: [string, string | null | undefined][] = [
    ["Version", car.nameCar === car.model ? null : car.nameCar],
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

  const currentIndex = Math.min(photoIndex, Math.max(photos.length - 1, 0));
  const currentPhoto = photos[currentIndex];
  const showPrevious = () => setPhotoIndex((currentIndex - 1 + photos.length) % photos.length);
  const showNext = () => setPhotoIndex((currentIndex + 1) % photos.length);

  // Informations essentielles, affichées en tête de fiche ; le tableau reprend tout le reste.
  const keyFacts = [
    ["Kilométrage", car.mileage == null ? null : formatMileage(car.mileage)],
    ["Année", car.years?.toString()],
    ["Carburant", car.fuelType?.libelle],
    ["Puissance", car.puissance],
  ].filter((fact): fact is [string, string] => Boolean(fact[1]));
  const reservationUrl = `/reservation?carId=${encodeURIComponent(car.id)}`;

  return (
    <main className="pb-28 lg:pb-20">
      <div className="fo-wrap pt-6">
        <Link className="fo-link text-[15px]" to="/voitures">← Retour à la liste</Link>
      </div>
      <article className="fo-wrap mt-5 grid gap-6 lg:grid-cols-[minmax(0,1.75fr)_minmax(340px,1fr)] lg:gap-8">
        <section className="min-w-0" aria-label="Photos de la voiture">
          {currentPhoto ? (
            <div>
              <div className="relative overflow-hidden rounded-[14px] bg-[#eef2fa]">
                <button
                  type="button"
                  onClick={() => viewerRef.current?.showModal()}
                  aria-label="Agrandir la photo"
                  className="block w-full !cursor-zoom-in"
                >
                  <img
                    key={currentPhoto.id}
                    src={currentPhoto.src}
                    alt={`${title || "Photo de la voiture"} – photo ${currentIndex + 1} sur ${photos.length}`}
                    referrerPolicy="no-referrer"
                    className="aspect-[4/3] w-full object-cover lg:aspect-[16/11]"
                  />
                </button>
                {photos.length > 1 && (
                  <>
                    <PhotoArrow side="left" onClick={showPrevious} />
                    <PhotoArrow side="right" onClick={showNext} />
                    <p className="absolute bottom-4 right-4 rounded-md bg-deep/80 px-3 py-1.5 text-sm font-medium text-white" aria-live="polite">
                      {currentIndex + 1} / {photos.length}
                    </p>
                  </>
                )}
              </div>

              {photos.length > 1 && (
                <ul className="mt-3 flex gap-2.5 overflow-x-auto p-0.5 pb-2">
                  {photos.map((item, index) => (
                    <li key={item.id} className="shrink-0">
                      <button
                        type="button"
                        onClick={() => setPhotoIndex(index)}
                        aria-label={`Afficher la photo ${index + 1}`}
                        aria-current={index === currentIndex}
                        className={`block overflow-hidden rounded-lg border-2 ${index === currentIndex ? "border-brand" : "border-transparent opacity-75 hover:opacity-100"}`}
                      >
                        <img
                          src={item.src}
                          alt=""
                          referrerPolicy="no-referrer"
                          loading="lazy"
                          className="h-[72px] w-24 object-cover sm:h-20 sm:w-28"
                        />
                      </button>
                    </li>
                  ))}
                </ul>
              )}
            </div>
          ) : (
            <div className="grid aspect-[16/10] place-items-center rounded-[14px] bg-[#eef2fa] text-muted">
              Aucune photo disponible
            </div>
          )}
          {mediaError && <p role="alert" className="fo-error mt-4">{mediaError}</p>}
        </section>

        <aside className="fo-panel self-start p-6 lg:sticky lg:top-[96px] lg:row-span-2 lg:p-7">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <p className="text-[15px] text-gold-dark">{car.category?.libelle ?? "Voiture"}</p>
            {car.status?.libelle && (
              <p className="rounded-md bg-[#eef2fa] px-2.5 py-1 text-sm font-semibold text-navy">{car.status.libelle}</p>
            )}
          </div>
          <h1 className="mt-2 text-[clamp(26px,2.6vw,34px)] font-bold leading-tight tracking-[-0.025em] text-navy">{title || "Détail de la voiture"}</h1>
          <p className="mt-4 text-[clamp(28px,2.8vw,36px)] font-bold leading-none tracking-[-0.025em] text-ink">{formatPrice(car.price)}</p>

          {keyFacts.length > 0 && (
            <dl className="mt-6 grid grid-cols-2 gap-px overflow-hidden rounded-lg border border-line bg-line">
              {keyFacts.map(([label, value]) => (
                <div key={label} className="bg-white p-3.5 last:odd:col-span-2">
                  <dt className="text-sm text-muted">{label}</dt>
                  <dd className="mt-0.5 font-semibold text-navy [overflow-wrap:anywhere]">{value}</dd>
                </div>
              ))}
            </dl>
          )}

          <div className="mt-6 grid gap-3">
            <Link to={reservationUrl} className="fo-btn w-full">Réserver cette voiture</Link>
            <Link to="/messages" className="fo-btn fo-btn--outline w-full">Nous contacter</Link>
          </div>
        </aside>

        <div className="grid min-w-0 gap-6">
          {car.description && (
            <section className="fo-panel p-6 lg:p-8">
              <h2 className="text-xl font-semibold tracking-tight text-navy">Description</h2>
              <p className="mt-3 max-w-[68ch] whitespace-pre-line leading-relaxed text-ink">{car.description}</p>
            </section>
          )}

          <section className="fo-panel p-6 lg:p-8">
            <h2 className="text-xl font-semibold tracking-tight text-navy">Caractéristiques</h2>
            <dl className="mt-4 grid gap-x-12 sm:grid-cols-2">
              {details.map(([label, value]) => (
                <div key={label} className="flex justify-between gap-6 border-b border-line py-3">
                  <dt className="text-muted">{label}</dt>
                  <dd className="text-right font-semibold text-navy">{value}</dd>
                </div>
              ))}
            </dl>
          </section>

          <section className="fo-panel p-6 lg:p-8">
            <h2 className="text-xl font-semibold tracking-tight text-navy">Réservation et paiement</h2>
            <ol className="m-0 mt-5 grid list-none gap-6 p-0 sm:grid-cols-3">
              {RESERVATION_STEPS.map((step, index) => (
                <li key={step.title}>
                  <span className="grid h-8 w-8 place-items-center rounded-full bg-navy text-sm font-semibold text-white" aria-hidden="true">{index + 1}</span>
                  <h3 className="mt-3 font-semibold text-navy">{step.title}</h3>
                  <p className="mt-1 text-[15px] leading-relaxed text-muted">{step.text}</p>
                </li>
              ))}
            </ol>
          </section>
        </div>
      </article>

      {/* Mobile : prix et réservation toujours accessibles. */}
      <div className="fixed inset-x-0 bottom-0 z-30 flex items-center justify-between gap-4 border-t border-line bg-white px-5 py-3 lg:hidden">
        <p className="text-lg font-bold leading-tight tracking-tight text-ink">{formatPrice(car.price)}</p>
        <Link to={reservationUrl} className="fo-btn shrink-0 px-7">Réserver</Link>
      </div>

      {currentPhoto && (
        <dialog
          ref={viewerRef}
          aria-label="Photo agrandie"
          onClick={(event) => {
            if (event.target === event.currentTarget) event.currentTarget.close();
          }}
          onKeyDown={(event) => {
            if (photos.length < 2) return;
            if (event.key === "ArrowLeft") showPrevious();
            if (event.key === "ArrowRight") showNext();
          }}
          className="m-0 h-dvh max-h-none w-screen max-w-none place-items-center bg-deep/95 p-4 backdrop:bg-deep/80 open:grid sm:p-12"
        >
          <img
            src={currentPhoto.src}
            alt={`${title || "Photo de la voiture"} – photo ${currentIndex + 1} sur ${photos.length}`}
            referrerPolicy="no-referrer"
            className="max-h-[calc(100dvh-96px)] max-w-full object-contain"
          />
          {photos.length > 1 && (
            <>
              <PhotoArrow side="left" onClick={showPrevious} />
              <PhotoArrow side="right" onClick={showNext} />
              <p className="absolute bottom-5 left-1/2 -translate-x-1/2 text-sm font-medium text-white">{currentIndex + 1} / {photos.length}</p>
            </>
          )}
          <button
            type="button"
            onClick={() => viewerRef.current?.close()}
            aria-label="Fermer la photo agrandie"
            className="absolute right-4 top-4 grid h-11 w-11 place-items-center rounded-full bg-white text-navy hover:bg-[#eef2fa]"
          >
            <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" aria-hidden="true"><path d="M6 6l12 12M18 6L6 18" /></svg>
          </button>
        </dialog>
      )}
    </main>
  );
}

function PhotoArrow({ side, onClick }: { side: "left" | "right"; onClick: () => void }) {
  return (
    <button
      type="button"
      onClick={onClick}
      aria-label={side === "left" ? "Photo précédente" : "Photo suivante"}
      className={`absolute top-1/2 grid h-11 w-11 -translate-y-1/2 place-items-center rounded-full bg-white text-navy shadow-[0_4px_14px_rgba(11,26,61,0.25)] hover:bg-[#eef2fa] ${side === "left" ? "left-4" : "right-4"}`}
    >
      <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
        <path d={side === "left" ? "M15 5l-7 7 7 7" : "M9 5l7 7-7 7"} />
      </svg>
    </button>
  );
}
