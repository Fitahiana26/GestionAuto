import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { getMedias } from "../services/mediaService";
import { getApiErrorMessage } from "../utils/errors";
import { decodeMediaUrl, facebookEmbedUrl, videoDateLabel } from "../utils/facebookVideo";

interface Video {
  id: string;
  url: string;
  date: string;
}

interface VideoGalleryProps {
  limit?: number;
  showMoreHref?: string;
}

export default function VideoGallery({ limit, showMoreHref }: VideoGalleryProps) {
  const [videos, setVideos] = useState<Video[]>([]);
  const [ignored, setIgnored] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const visibleVideos = limit ? videos.slice(0, limit) : videos;

  useEffect(() => {
    let active = true;

    async function load() {
      try {
        const medias = await getMedias();
        if (!active) return;
        const valid: Video[] = [];
        let invalid = 0;
        for (const item of Array.isArray(medias) ? medias : []) {
          const url = decodeMediaUrl(item.url);
          if (url) valid.push({ id: String(item.id), url, date: item.date ?? "" });
          else invalid++;
        }
        setVideos(valid);
        setIgnored(invalid);
      } catch (requestError: unknown) {
        if (active) setError(getApiErrorMessage(requestError, "Impossible de charger les vidéos."));
      } finally {
        if (active) setLoading(false);
      }
    }

    void load();
    return () => {
      active = false;
    };
  }, []);

  return (
    <section id="videos" className="bg-navy text-white" aria-labelledby="videos-title">
      <div className="fo-wrap py-16 lg:py-24">
        <h2 id="videos-title" className="fo-title !text-white">Nos vidéos</h2>
        <p className="mt-3 max-w-xl text-[17px] leading-relaxed text-white/80">
          Découvrez nos voitures en vidéo. Cliquez sur une vidéo pour la regarder sur Facebook.
        </p>

        {loading && <p role="status" className="mt-10 text-white/80">Chargement des vidéos…</p>}
        {error && <p role="alert" className="mt-10 text-red-200">{error}</p>}
        {!loading && !error && videos.length === 0 && (
          <p className="mt-10 text-white/80">Aucune vidéo disponible pour le moment.</p>
        )}
        {ignored > 0 && (
          <p role="alert" className="mt-6 text-sm text-red-200">
            {ignored} lien(s) vidéo ignoré(s) : URL Base64 invalide ou non Facebook.
          </p>
        )}

        {videos.length > 0 && (
          <div className="mt-10 grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
            {visibleVideos.map((video) => {
              return (
                <a
                  key={video.id}
                  href={video.url}
                  target="_blank"
                  rel="noopener noreferrer"
                  aria-label="Regarder cette vidéo sur Facebook"
                  className="group block overflow-hidden rounded-[14px] bg-white text-ink transition-transform duration-300 hover:-translate-y-1"
                >
                  <div className="relative grid aspect-video place-items-center overflow-hidden bg-gradient-to-br from-navy via-brand to-gold">
                    <iframe
                      src={facebookEmbedUrl(video.url)}
                      title="Aperçu vidéo Facebook"
                      loading="lazy"
                      tabIndex={-1}
                      aria-hidden="true"
                      referrerPolicy="strict-origin-when-cross-origin"
                      className="pointer-events-none absolute inset-0 h-full w-full border-0"
                    />
                    <span className="relative grid h-14 w-14 place-items-center rounded-full bg-white/95 text-brand shadow-lg" aria-hidden="true">
                      <svg viewBox="0 0 24 24" width="26" height="26" fill="currentColor" className="ml-1"><path d="M8 5v14l11-7z" /></svg>
                    </span>
                  </div>
                  <div className="p-5">
                    <strong className="block text-[17px] font-semibold text-navy">Vidéo Facebook</strong>
                    <time dateTime={video.date} className="mt-1 block text-sm text-muted">{videoDateLabel(video.date)}</time>
                  </div>
                </a>
              );
            })}
          </div>
        )}
        {limit && showMoreHref && videos.length > limit && (
          <div className="mt-10 text-center">
            <Link
              to={showMoreHref}
              className="fo-btn fo-btn--ghost"
            >
              Voir plus
            </Link>
          </div>
        )}
      </div>
    </section>
  );
}
