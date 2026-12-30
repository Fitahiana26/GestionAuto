import { useState, type FormEvent } from "react";
import { Link } from "react-router-dom";
import DashboardLink from "../../components/DashboardLink";
import axios from "axios";
import { api } from "../../services/apiClient";
import { getApiErrorMessage } from "../../utils/errors";

interface CreatedMedia {
  id: string;
  date: string;
  description: string;
  url: string;
}

export default function VideoMediaPage() {
  const [url, setUrl] = useState("");
  const [description, setDescription] = useState("");
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setError("");
    setSuccess("");
    setIsSubmitting(true);

    try {
      const { data } = await api.post<CreatedMedia>("/medias/videos", { url, description });
      setSuccess(`Vidéo ajoutée. Date d'enregistrement : ${data.date}.`);
      setUrl("");
      setDescription("");
    } catch (requestError: unknown) {
      setError(
        axios.isAxiosError(requestError)
          ? getApiErrorMessage(requestError, "Impossible d'ajouter la vidéo.")
          : "Une erreur inattendue est survenue pendant l'ajout.",
      );
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <main>
      <p style={{ display: "flex", flexWrap: "wrap", gap: "4px 20px" }}><Link to="/admin/medias/videos">Voir la liste des vidéos</Link><DashboardLink /></p>
      <h1>Ajouter une vidéo Facebook</h1>
      <p>
        Collez le lien HTTPS d'une vidéo Facebook et ajoutez sa description.
        Le backend encode le lien en Base64 et enregistre automatiquement la date du jour.
      </p>

      <form onSubmit={handleSubmit} className="admin-form-panel">
        <label htmlFor="video-url">URL de la vidéo Facebook</label>
        <input
          id="video-url"
          type="url"
          value={url}
          onChange={(event) => setUrl(event.target.value)}
          placeholder="https://www.facebook.com/reel/..."
          maxLength={6000}
          required
        />

        <label htmlFor="video-description">Description</label>
        <textarea
          id="video-description"
          value={description}
          onChange={(event) => setDescription(event.target.value)}
          maxLength={2000}
          rows={4}
          required
        />

        <p>La date est définie automatiquement à la date d'ajout.</p>
        <button type="submit" disabled={isSubmitting}>
          {isSubmitting ? "Ajout en cours…" : "Ajouter la vidéo"}
        </button>
      </form>

      {error && <p role="alert">{error}</p>}
      {success && <p role="status" className="admin-reservations-success">{success}</p>}
    </main>
  );
}
