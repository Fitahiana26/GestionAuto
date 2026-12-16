import { useEffect, useState } from "react";

/** Média tel que renvoyé par GET /api/car-medias (la voiture est incluse dans chaque média). */
interface CarMediaWithCar {
    id: string;
    url: string;
    car?: { id: string } | null;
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

/**
 * Retourne un objet { idVoiture: urlPremierePhoto }.
 * Un seul appel à /api/car-medias pour toute la liste.
 * En cas d'erreur, retourne un objet vide : les cartes gardent leur image de remplacement.
 */
export function useCoverPhotos(): Record<string, string> {
    const [covers, setCovers] = useState<Record<string, string>>({});

    useEffect(() => {
        let active = true;

        async function load() {
            try {
                const response = await fetch("/api/car-medias");
                if (!response.ok) throw new Error("Photos indisponibles.");
                const medias: CarMediaWithCar[] = await response.json();

                const result: Record<string, string> = {};
                for (const media of medias) {
                    const carId = media.car?.id;
                    const src = media.url ? mediaUrl(media.url) : null;
                    if (carId && src && !(carId in result)) result[carId] = src;
                }
                if (active) setCovers(result);
            } catch {
                if (active) setCovers({});
            }
        }

        void load();
        return () => {
            active = false;
        };
    }, []);

    return covers;
}