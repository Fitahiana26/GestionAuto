import { Link } from "react-router-dom";
import type { Car } from "../types/Car";

interface Props {
    voiture: Car;
}

function VoitureCard({ voiture }: Props) {
    const title = [voiture.brand?.libelle, voiture.nameCar, voiture.model]
        .filter(Boolean)
        .join(" ");

    return (
        <article className="car-card">
            <div className="car-card__body">
                <p className="car-card__category">{voiture.category?.libelle ?? "Voiture"}</p>
                <h2>{title || "Voiture sans nom"}</h2>
                <p className="car-card__price">
                    {voiture.price == null
                        ? "Prix sur demande"
                        : `${voiture.price.toLocaleString("fr-FR")} Ar`}
                </p>
                <p>
                    {[voiture.years, voiture.fuelType?.libelle, voiture.mileage == null
                        ? null
                        : `${voiture.mileage.toLocaleString("fr-FR")} km`]
                        .filter(Boolean)
                        .join(" · ")}
                </p>
                {voiture.status?.libelle && (
                    <p className="car-card__status">{voiture.status.libelle}</p>
                )}
            </div>
            <Link className="car-card__link" to={`/voitures/${encodeURIComponent(voiture.id)}`}>
                Voir les détails
            </Link>
        </article>
    );
}

export default VoitureCard;