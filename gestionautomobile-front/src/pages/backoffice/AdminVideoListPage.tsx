import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import DashboardLink from "../../components/DashboardLink";
import { useAuth } from "../../hooks/useAuth";
import { deleteMedia, getMedias, type MediaItem } from "../../services/mediaService";
import { getApiErrorMessage } from "../../utils/errors";
import { decodeMediaUrl, facebookEmbedUrl, videoDateLabel } from "../../utils/facebookVideo";
import "./AdminFaqPage.css";
import "./AdminVideoListPage.css";

export default function AdminVideoListPage() {
  const { can } = useAuth();
  const [videos, setVideos] = useState<MediaItem[] | null>(null);
  const [search, setSearch] = useState("");
  const [deletingId, setDeletingId] = useState<string | null>(null);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  useEffect(() => {
    let active = true;
    getMedias()
      .then((data) => {
        // La plus récente en premier.
        if (active) setVideos([...data].sort((a, b) => (b.date ?? "").localeCompare(a.date ?? "")));
      })
      .catch((requestError: unknown) => {
        if (active) setError(getApiErrorMessage(requestError, "Impossible de charger les vidéos."));
      });
    return () => { active = false; };
  }, []);

  async function handleDelete(video: MediaItem) {
    const name = video.description?.trim() || `Vidéo du ${videoDateLabel(video.date)}`;
    if (!window.confirm(`Voulez-vous vraiment supprimer cette vidéo ? Elle ne sera plus visible sur le site.\n\n${name}`)) return;

    setError("");
    setSuccess("");
    setDeletingId(video.id);
    try {
      await deleteMedia(video.id);
      setVideos((current) => current?.filter((item) => item.id !== video.id) ?? null);
      setSuccess("La vidéo a été supprimée avec succès.");
    } catch (requestError: unknown) {
      setError(getApiErrorMessage(requestError, "Impossible de supprimer cette vidéo."));
    } finally {
      setDeletingId(null);
    }
  }

  const query = search.trim().toLowerCase();
  const visible = (videos ?? []).filter((video) =>
    `${video.description ?? ""} ${videoDateLabel(video.date)}`.toLowerCase().includes(query));

  return (
    <main className="admin-faq-page">
      <header className="admin-faq-header">
        <div>
          <p className="admin-faq-eyebrow">Administration</p>
          <h1>Gestion des vidéos</h1>
          <p>Consultez et supprimez les vidéos Facebook affichées sur votre site.</p>
        </div>
        <div className="admin-faq-actions">
          {can("CONTENU_SITE_CREER") && <Link to="/admin/medias/videos/nouvelle">Ajouter une vidéo</Link>}
          <DashboardLink />
        </div>
      </header>

      {error && <p className="admin-faq-error" role="alert">{error}</p>}
      {success && <p className="admin-faq-success" role="status">{success}</p>}

      <section className="admin-faq-list-section">
        <div className="admin-faq-list-header">
          <div>
            <h2>Liste des vidéos</h2>
            {videos && <p>{videos.length} vidéo(s) enregistrée(s)</p>}
          </div>
          <input type="search" className="admin-faq-search" aria-label="Rechercher une vidéo"
            placeholder="Rechercher une vidéo..." value={search} onChange={(event) => setSearch(event.target.value)} />
        </div>

        {!videos ? (
          !error && <p role="status">Chargement des vidéos...</p>
        ) : visible.length === 0 ? (
          <p>{query ? "Aucune vidéo ne correspond à votre recherche." : "Aucune vidéo enregistrée pour le moment."}</p>
        ) : (
          <div className="admin-faq-list">
            {visible.map((video) => {
              const url = decodeMediaUrl(video.url);
              return (
                <article className="admin-faq-item" key={video.id}>
                  <div className="admin-video-preview">
                    {url
                      ? <iframe src={facebookEmbedUrl(url)} title="Aperçu vidéo Facebook" loading="lazy" tabIndex={-1}
                          aria-hidden="true" referrerPolicy="strict-origin-when-cross-origin" />
                      : <span>Aperçu indisponible</span>}
                  </div>
                  <div className="admin-faq-item-content">
                    <h3>{video.description?.trim() || "Sans description"}</h3>
                    <p>Ajoutée le <time dateTime={video.date ?? undefined}>{videoDateLabel(video.date)}</time></p>
                    {url
                      ? <a href={url} target="_blank" rel="noopener noreferrer">Voir sur Facebook</a>
                      : <p className="admin-video-invalid">Lien Facebook invalide : cette vidéo n’apparaît pas sur le site.</p>}
                  </div>
                  {can("CONTENU_SITE_SUPPRIMER") && (
                    <div className="admin-faq-item-actions">
                      <button type="button" disabled={deletingId !== null} onClick={() => void handleDelete(video)}>
                        {deletingId === video.id ? "Suppression..." : "Supprimer"}
                      </button>
                    </div>
                  )}
                </article>
              );
            })}
          </div>
        )}
      </section>
    </main>
  );
}
