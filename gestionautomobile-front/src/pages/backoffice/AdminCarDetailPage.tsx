import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import type { Car, CarMedia } from "../../types/Car";
import { getAdminCars } from "../../services/adminCarService";
import { getCarMedias } from "../../services/carService";
import { useAuth } from "../../hooks/useAuth";
import CarPhotoManager from "../../components/CarPhotoManager";
import { getApiErrorMessage } from "../../utils/errors";
import "./AdminCarDetailPage.css";

/**
 * Champs internes renvoyés par /api/admin/cars. Ils sont optionnels ici :
 * s'ils sont déjà dans ton type Car, tu peux supprimer cette déclaration et utiliser Car directement.
 */
type AdminCar = Car & {
    chassisNumber?: string | null;
    registrationNumber?: string | null;
    purchasePrice?: number | null;
    dateAdded?: string | null;
};

function formatPrice(price: number | null | undefined): string {
    return price == null ? "Non renseigné" : `${price.toLocaleString("fr-FR")} Ar`;
}

function formatMileage(mileage: number | null | undefined): string {
    return mileage == null ? "Non renseigné" : `${mileage.toLocaleString("fr-FR")} km`;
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

export default function AdminCarDetailPage() {
    const { id } = useParams<{ id: string }>();
    const { role } = useAuth();
    const [car, setCar] = useState<AdminCar | null>(null);
    const [media, setMedia] = useState<CarMedia[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [mediaError, setMediaError] = useState("");
    const [photoIndex, setPhotoIndex] = useState(0);

    useEffect(() => {
        let active = true;

        async function load() {
            if (!id) {
                setError("Identifiant de voiture manquant.");
                setLoading(false);
                return;
            }

            setLoading(true);
            setError("");
            setMediaError("");
            setCar(null);
            setMedia([]);
            setPhotoIndex(0);

            try {
                // On réutilise la liste admin (fiche complète) et on retrouve la voiture par son id.
                const cars = (await getAdminCars()) as AdminCar[];
                const found = cars.find((item) => item.id === id);
                if (!active) return;
                if (!found) {
                    setError("Voiture introuvable.");
                    return;
                }
                setCar(found);

                try {
                    const medias = await getCarMedias(id);
                    if (active) setMedia(medias);
                } catch (mediaRequestError: unknown) {
                    if (active) {
                        setMediaError(getApiErrorMessage(
                            mediaRequestError,
                            "Les détails sont disponibles, mais les photos n’ont pas pu être chargées.",
                        ));
                    }
                }
            } catch (carRequestError: unknown) {
                if (active) setError(getApiErrorMessage(carRequestError, "Impossible de charger cette voiture."));
            } finally {
                if (active) setLoading(false);
            }
        }

        void load();
        return () => {
            active = false;
        };
    }, [id]);

    if (loading) {
        return <main className="admin-car-detail"><p role="status">Chargement de la fiche…</p></main>;
    }

    if (error || !car) {
        return (
            <main className="admin-car-detail">
                <p className="admin-car-detail-error" role="alert">{error || "Voiture introuvable."}</p>
                <Link to="/admin/voitures">← Retour à la liste des voitures</Link>
            </main>
        );
    }

    const title = [car.brand?.libelle, car.model].filter(Boolean).join(" ") || "Voiture";

    const sections: { heading: string; rows: [string, string][] }[] = [
        {
            heading: "Informations générales",
            rows: [
                ["Marque", car.brand?.libelle ?? "Non renseignée"],
                ["Modèle", car.model ?? "Non renseigné"],
                ["Année", car.years?.toString() ?? "Non renseignée"],
                ["Catégorie", car.category?.libelle ?? "Non renseignée"],
                ["Statut", car.status?.libelle ?? "Non renseigné"],
                ["Date d'ajout", car.dateAdded ?? "Non renseignée"],
            ],
        },
        {
            heading: "Caractéristiques",
            rows: [
                ["Puissance", car.puissance ?? "Non renseignée"],
                ["Carburant", car.fuelType?.libelle ?? "Non renseigné"],
                ["Consommation", car.consumption ?? "Non renseignée"],
                ["Kilométrage", formatMileage(car.mileage)],
                ["Couleur", car.color ?? "Non renseignée"],
            ],
        },
        {
            heading: "Données internes",
            rows: [
                ["Prix de vente", formatPrice(car.price)],
                // Le serveur ne l'envoie qu'au Super Administrateur.
                ...(role === "SUPER_ADMIN"
                    ? [["Prix d'achat", formatPrice(car.purchasePrice)] as [string, string]]
                    : []),
                ["Numéro de châssis", car.chassisNumber ?? "Non renseigné"],
                ["Immatriculation", car.registrationNumber ?? "Non renseignée"],
            ],
        },
    ];

    const photos = media.flatMap((item) => {
        const src = item.url ? mediaUrl(item.url) : null;
        return src ? [{ id: item.id, src }] : [];
    });
    const currentIndex = Math.min(photoIndex, Math.max(photos.length - 1, 0));
    const currentPhoto = photos[currentIndex];
    const showPrevious = () => setPhotoIndex((currentIndex - 1 + photos.length) % photos.length);
    const showNext = () => setPhotoIndex((currentIndex + 1) % photos.length);

    const handleUploaded = (created: CarMedia[]) => setMedia((current) => [...current, ...created]);
    const handleDeleted = (mediaId: string) => setMedia((current) => current.filter((item) => item.id !== mediaId));

    return (
        <main className="admin-car-detail">
            <header className="admin-car-detail-header">
                <p className="admin-car-detail-eyebrow">Administration · Fiche voiture</p>
                <h1>{title}</h1>
                <p className="admin-car-detail-links">
                    <Link to="/admin/voitures">← Retour à la liste</Link>
                    {" · "}
                    <Link to={`/voitures/${encodeURIComponent(car.id)}`} target="_blank" rel="noreferrer">
                        Voir la page publique
                    </Link>
                </p>
            </header>

            <div className="admin-car-detail-layout">
                <section aria-label="Photos de la voiture">
                    {currentPhoto ? (
                        <div>
                            <div className="admin-carousel">
                                <img
                                    key={currentPhoto.id}
                                    src={currentPhoto.src}
                                    alt={`${title} – photo ${currentIndex + 1} sur ${photos.length}`}
                                    referrerPolicy="no-referrer"
                                />
                                {photos.length > 1 && (
                                    <>
                                        <button type="button" className="admin-carousel-btn prev" onClick={showPrevious} aria-label="Photo précédente">‹</button>
                                        <button type="button" className="admin-carousel-btn next" onClick={showNext} aria-label="Photo suivante">›</button>
                                        <p className="admin-carousel-count" aria-live="polite">{currentIndex + 1} / {photos.length}</p>
                                    </>
                                )}
                            </div>

                            {photos.length > 1 && (
                                <ul className="admin-carousel-thumbs">
                                    {photos.map((item, index) => (
                                        <li key={item.id}>
                                            <button
                                                type="button"
                                                onClick={() => setPhotoIndex(index)}
                                                aria-label={`Afficher la photo ${index + 1}`}
                                                aria-current={index === currentIndex}
                                                className={index === currentIndex ? "active" : ""}
                                            >
                                                <img src={item.src} alt="" referrerPolicy="no-referrer" loading="lazy" />
                                            </button>
                                        </li>
                                    ))}
                                </ul>
                            )}
                        </div>
                    ) : (
                        <div className="admin-carousel-empty">Aucune photo disponible</div>
                    )}
                    {mediaError && <p className="admin-car-detail-error" role="alert">{mediaError}</p>}
                    <CarPhotoManager
                        carId={car.id}
                        photos={photos.map((item) => ({ id: item.id, src: item.src }))}
                        onUploaded={handleUploaded}
                        onDeleted={handleDeleted}
                    />
                </section>

                <section aria-label="Informations de la voiture">
                    {car.description && <p className="admin-car-detail-description">{car.description}</p>}
                    {sections.map((section) => (
                        <div className="admin-car-detail-section" key={section.heading}>
                            <h2>{section.heading}</h2>
                            <dl>
                                {section.rows.map(([label, value]) => (
                                    <div key={label}>
                                        <dt>{label}</dt>
                                        <dd>{value}</dd>
                                    </div>
                                ))}
                            </dl>
                        </div>
                    ))}
                </section>
            </div>
        </main>
    );
}