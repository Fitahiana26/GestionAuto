import { Link } from "react-router-dom";
import type { Car } from "../types/Car";
import { carTitle, formatMileage, formatPrice } from "../utils/carDisplay";
import CarPicture from "./CarPicture";
import "./CarCatalogue.css";

interface Props {
    voiture: Car;
    /** URL de la première photo de la voiture (optionnelle). */
    photo?: string;
    favorite?: boolean;
    /** Sans cette fonction, le cœur n'est pas affiché. */
    onFavorite?: () => void;
    compared?: boolean;
    compareDisabled?: boolean;
    /** Sans cette fonction, la case « Comparer » n'est pas affichée. */
    onCompare?: () => void;
}

/** Une voiture sur sa place de parking (à placer dans une section .parking). */
function VoitureCard({
    voiture, photo, favorite = false, onFavorite, compared = false, compareDisabled = false, onCompare,
}: Props) {
    const title = carTitle(voiture);
    const details = [voiture.years, formatMileage(voiture.mileage), voiture.fuelType?.libelle, voiture.category?.libelle]
        .filter((detail) => detail != null && detail !== "");
    const path = `/voitures/${encodeURIComponent(voiture.id)}`;

    return (
        <article className="pk-bay" data-id={voiture.id}>
            <div className="pk-bay-top">
                <span className="pk-badge">{voiture.status?.libelle}</span>
                {onFavorite && (
                    <button type="button" className="pk-fav" aria-pressed={favorite} onClick={onFavorite}
                        aria-label={`${title} : ajouter aux favoris`}>
                        <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2"
                            strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                            <path d="M12 20s-7-4.4-7-10a4 4 0 0 1 7-2.6A4 4 0 0 1 19 10c0 5.6-7 10-7 10z" />
                        </svg>
                    </button>
                )}
            </div>
            <div className="pk-car">
                <CarPicture car={voiture} photo={photo} />
            </div>
            <h3 className="pk-name">
                {/* Le lien couvre toute la place : elle est cliquable partout. */}
                <Link to={path} className="pk-open">{title}</Link>
            </h3>
            <p className="pk-meta">{details.map((detail, index) => <span key={index}>{detail}</span>)}</p>
            <p className="pk-price">{formatPrice(voiture.price)}</p>
            <div className="pk-actions">
                <Link to={path} className="pk-btn pk-btn--line" aria-hidden="true" tabIndex={-1}>Voir la fiche</Link>
                {onCompare && (
                    <label className="pk-cmp">
                        <input type="checkbox" checked={compared} disabled={compareDisabled} onChange={onCompare}
                            aria-label={`Comparer ${title}`} />
                        Comparer
                    </label>
                )}
            </div>
        </article>
    );
}

export default VoitureCard;
