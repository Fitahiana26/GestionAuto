import { Link } from "react-router-dom";
import type { Car } from "../types/Car";

interface Props {
    voiture: Car;
    /** URL de la première photo de la voiture (optionnelle). */
    photo?: string;
}

function VoitureCard({ voiture, photo }: Props) {
    const title = [voiture.brand?.libelle, voiture.nameCar, voiture.model]
        .filter(Boolean)
        .join(" ");
    const details = [voiture.years, voiture.fuelType?.libelle, voiture.mileage == null
        ? null
        : `${voiture.mileage.toLocaleString("fr-FR")} km`]
        .filter(Boolean)
        .join(" · ");

    return (
        <article className="group flex flex-col bg-white transition-shadow duration-300 hover:shadow-[0_18px_40px_-18px_rgba(20,47,102,0.35)]">
            <Link
                to={`/voitures/${encodeURIComponent(voiture.id)}`}
                className="relative grid aspect-[16/10] place-items-center overflow-hidden bg-gradient-to-br from-[#eef2fa] to-[#dfe6f3]"
                aria-hidden="true"
                tabIndex={-1}
            >
                {photo ? (
                    <img
                        src={photo}
                        alt=""
                        loading="lazy"
                        referrerPolicy="no-referrer"
                        className="absolute inset-0 h-full w-full object-cover transition-transform duration-500 group-hover:scale-105"
                    />
                ) : (
                    <svg viewBox="0 0 120 48" className="w-3/5 text-navy/25 transition-transform duration-500 group-hover:scale-105"
                        fill="none" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" strokeLinejoin="round">
                        <path d="M6 34h108M10 34l5-14 14-6h44l16 10 18 4v6" />
                        <circle cx="32" cy="36" r="6" />
                        <circle cx="90" cy="36" r="6" />
                    </svg>
                )}
                {voiture.status?.libelle && (
                    <span className="absolute left-4 top-4 bg-white px-3 py-1 text-[11px] font-semibold uppercase tracking-[0.16em] text-navy">
                        {voiture.status.libelle}
                    </span>
                )}
            </Link>
            <div className="flex flex-1 flex-col p-6">
                <p className="text-[11px] font-semibold uppercase tracking-[0.22em] text-gold">
                    {voiture.category?.libelle ?? "Voiture"}
                </p>
                <h2 className="mt-2 text-xl font-normal leading-snug text-navy">
                    {title || "Voiture sans nom"}
                </h2>
                {details && <p className="mt-2 text-sm text-muted">{details}</p>}
                <p className="mt-5 text-lg font-medium text-ink">
                    {voiture.price == null
                        ? "Prix sur demande"
                        : `${voiture.price.toLocaleString("fr-FR")} Ar`}
                </p>
                <Link
                    to={`/voitures/${encodeURIComponent(voiture.id)}`}
                    className="mt-6 inline-flex items-center gap-3 border-t border-line pt-5 text-[12px] font-semibold uppercase tracking-[0.18em] text-brand transition-colors group-hover:text-navy"
                >
                    Voir les détails
                    <span aria-hidden="true" className="transition-transform duration-300 group-hover:translate-x-1.5">→</span>
                </Link>
            </div>
        </article>
    );
}

export default VoitureCard;