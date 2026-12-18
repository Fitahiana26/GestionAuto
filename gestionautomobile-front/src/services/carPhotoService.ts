import type { CarMedia } from "../types/Car";
import { api } from "./apiClient";

/**
 * Envoie 1 à 10 images et les rattache à la voiture. Retourne les médias créés.
 * Le client `api` ajoute lui-même le token JWT et l'adresse du backend.
 */
export async function uploadCarPhotos(carId: string, files: File[]): Promise<CarMedia[]> {
    const body = new FormData();
    files.forEach((file) => body.append("files", file));

    const { data } = await api.post<CarMedia[]>(
        `/car-medias/car/${encodeURIComponent(carId)}/upload`,
        body,
        // Axios calcule lui-même le séparateur (boundary) du multipart.
        { headers: { "Content-Type": "multipart/form-data" } },
    );
    return data;
}

/** Supprime une photo (la ligne car_media et le fichier). */
export async function deleteCarPhoto(mediaId: string): Promise<void> {
    await api.delete(`/car-medias/${encodeURIComponent(mediaId)}`);
}