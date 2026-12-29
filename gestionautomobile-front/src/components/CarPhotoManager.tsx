import { useState } from "react";
import type { CarMedia } from "../types/Car";
import { deleteCarPhoto, uploadCarPhotos } from "../services/carPhotoService";
import { getApiErrorMessage } from "../utils/errors";
import { useAuth } from "../hooks/useAuth";
import PhotoPicker from "./PhotoPicker";
import "./CarPhotoManager.css";

interface ExistingPhoto {
    id: string;
    src: string;
}

interface Props {
    carId: string;
    /** Photos déjà enregistrées (adresses déjà vérifiées par le parent). */
    photos: ExistingPhoto[];
    /** Appelé avec les nouveaux médias créés après un envoi réussi. */
    onUploaded: (created: CarMedia[]) => void;
    /** Appelé avec l'id du média supprimé après une suppression réussie. */
    onDeleted: (mediaId: string) => void;
}

export default function CarPhotoManager({ carId, photos, onUploaded, onDeleted }: Props) {
    const { can } = useAuth();
    const canAdd = can("VEHICULES_CREER") || can("VEHICULES_MODIFIER");
    const canDelete = can("VEHICULES_SUPPRIMER");
    const [files, setFiles] = useState<File[]>([]);
    const [uploading, setUploading] = useState(false);
    const [deletingId, setDeletingId] = useState<string | null>(null);
    const [error, setError] = useState("");
    const [success, setSuccess] = useState("");

    async function handleUpload() {
        if (files.length === 0) return;
        setError("");
        setSuccess("");
        setUploading(true);
        try {
            const created = await uploadCarPhotos(carId, files);
            onUploaded(created);
            setFiles([]);
            setSuccess(`${created.length} photo(s) ajoutée(s).`);
        } catch (uploadError: unknown) {
            setError(getApiErrorMessage(uploadError, "Impossible d'envoyer les photos."));
        } finally {
            setUploading(false);
        }
    }

    async function handleDelete(mediaId: string) {
        if (!window.confirm("Supprimer définitivement cette photo ?")) return;
        setError("");
        setSuccess("");
        setDeletingId(mediaId);
        try {
            await deleteCarPhoto(mediaId);
            onDeleted(mediaId);
            setSuccess("Photo supprimée.");
        } catch (deleteError: unknown) {
            setError(getApiErrorMessage(deleteError, "Impossible de supprimer la photo."));
        } finally {
            setDeletingId(null);
        }
    }

    if (!canAdd && !canDelete) return null;

    return (
        <section className="car-photo-manager" aria-label="Gestion des photos">
            <h2>Gérer les photos</h2>

            {photos.length > 0 ? (
                <ul className="car-photo-manager-list">
                    {photos.map((photo, index) => (
                        <li key={photo.id}>
                            <img src={photo.src} alt={`Photo ${index + 1}`} referrerPolicy="no-referrer" loading="lazy" />
                            {canDelete && <button
                                type="button"
                                disabled={deletingId === photo.id || uploading}
                                onClick={() => void handleDelete(photo.id)}
                            >
                                {deletingId === photo.id ? "Suppression…" : "Supprimer"}
                            </button>}
                        </li>
                    ))}
                </ul>
            ) : (
                <p className="car-photo-manager-empty">Aucune photo enregistrée pour cette voiture.</p>
            )}

            {canAdd && <>
            <h3>Ajouter des photos</h3>
            <PhotoPicker files={files} onChange={setFiles} disabled={uploading} />

            <button
                type="button"
                className="car-photo-manager-send"
                disabled={files.length === 0 || uploading}
                onClick={() => void handleUpload()}
            >
                {uploading ? "Envoi en cours…" : `Envoyer ${files.length || ""} photo(s)`}
            </button>
            </>}

            {error && <p className="car-photo-manager-error" role="alert">{error}</p>}
            {success && <p className="car-photo-manager-success" role="status">{success}</p>}
        </section>
    );
}
