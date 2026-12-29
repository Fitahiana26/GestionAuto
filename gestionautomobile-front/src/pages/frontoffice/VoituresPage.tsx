import { useVoitures } from "../../hooks/useVoitures";
import CarCatalogue from "../../components/CarCatalogue";
import { useCoverPhotos } from "../../hooks/useCoverPhotos";

function VoituresPage() {
    const { voitures, loading, error } = useVoitures();
    const covers = useCoverPhotos();

    return (
        <main className="parking">
            <div className="fo-wrap">
                <div className="pk-head">
                    <h1 className="pk-title">Toutes nos voitures</h1>
                    <p className="pk-sub">Filtrez, comparez, puis ouvrez la fiche de celle qui vous plaît.</p>
                </div>
                {loading && <p role="status" className="pk-gap">Chargement des voitures…</p>}
                {error && <p role="alert" className="fo-error pk-gap">Impossible de charger les voitures : {error}</p>}
                {!loading && !error && voitures.length === 0 && (
                    <p className="pk-gap">Aucune voiture n’est disponible pour le moment.</p>
                )}
                {!loading && !error && voitures.length > 0 && <CarCatalogue voitures={voitures} covers={covers} />}
            </div>
        </main>
    );
}

export default VoituresPage;
