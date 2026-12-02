import { useVoitures } from "../../hooks/useVoitures";
import VoitureCard from "../../components/VoitureCard";
import "./CarPages.css";

function VoituresPage() {
    const { voitures, loading, error } = useVoitures();

    return (
        <main className="car-list-page">
            <header className="car-list-header">
                <p className="car-list-eyebrow">Ride Korea</p>
                <h1>Nos voitures</h1>
                <p>Découvrez les véhicules disponibles et consultez leur fiche détaillée.</p>
            </header>
            {loading && <p role="status">Chargement des voitures…</p>}
            {error && <p role="alert">Impossible de charger les voitures : {error}</p>}
            {!loading && !error && voitures.length === 0 && (
                <p>Aucune voiture n’est disponible pour le moment.</p>
            )}
            {!loading && !error && voitures.length > 0 && (
                <section className="car-grid" aria-label="Liste des voitures">
                    {voitures.map((voiture) => (
                        <VoitureCard key={voiture.id} voiture={voiture} />
                    ))}
                </section>
            )}
        </main>
    );
}

export default VoituresPage;