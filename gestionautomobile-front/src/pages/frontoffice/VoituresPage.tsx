import { useVoitures } from "../../hooks/useVoitures";
import VoitureCard from "../../components/VoitureCard";
import PageHeading from "../../components/PageHeading";
import { useCoverPhotos } from "../../hooks/useCoverPhotos";

function VoituresPage() {
    const { voitures, loading, error } = useVoitures();
    const covers = useCoverPhotos();

    return (
        <main>
            <PageHeading eyebrow="Ride Korea" title="Nos voitures">
                Découvrez les véhicules disponibles et consultez leur fiche détaillée.
            </PageHeading>
            <div className="mx-auto max-w-[1200px] px-6 pb-16 lg:px-8">
                {loading && <p role="status" className="text-muted">Chargement des voitures…</p>}
                {error && <p role="alert" className="text-red-700">Impossible de charger les voitures : {error}</p>}
                {!loading && !error && voitures.length === 0 && (
                    <p className="text-muted">Aucune voiture n’est disponible pour le moment.</p>
                )}
                {!loading && !error && voitures.length > 0 && (
                    <section
                        className="grid gap-5 sm:grid-cols-2 md:grid-cols-3 xl:grid-cols-4"
                        aria-label="Liste des voitures"
                    >
                        {voitures.map((voiture) => (
                            <VoitureCard key={voiture.id} voiture={voiture} photo={covers[voiture.id]} />
                        ))}
                    </section>
                )}
            </div>
        </main>
    );
}

export default VoituresPage;
