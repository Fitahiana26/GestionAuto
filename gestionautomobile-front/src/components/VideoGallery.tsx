import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { getMedias } from "../services/mediaService";
import { getApiErrorMessage } from "../utils/errors";

interface Video {
  id: string;
  url: string;
  date: string;
}

interface VideoGalleryProps {
  limit?: number;
  showMoreHref?: string;
}

const ALLOWED_HOSTS = ["facebook.com", "www.facebook.com", "m.facebook.com", "fb.watch"];

/**
 * Le backend stocke le lien en Base64 : on le décode puis on n'accepte que
 * les liens https vers Facebook (jamais d'URL arbitraire dans une iframe).
 */
function decodeMediaUrl(value: string | null): string | null {
  if (typeof value !== "string" || !value.trim()) return null;
  let decoded = value.trim();
  try {
    if (!/^https?:\/\//i.test(decoded)) {
      decoded = decoded
        .replace(/^data:[^,]*;base64,/i, "")
        .replace(/-/g, "+")
        .replace(/_/g, "/")
        .replace(/\s/g, "");
      while (decoded.length % 4) decoded += "=";
      const binary = atob(decoded);
      const bytes = Uint8Array.from(binary, (char) => char.charCodeAt(0));
      decoded = new TextDecoder("utf-8").decode(bytes).trim();
    }
    const url = new URL(decoded);
    if (url.protocol !== "https:" || !ALLOWED_HOSTS.includes(url.hostname.toLowerCase())) return null;
    return url.href;
  } catch {
    return null;
  }
}

function dateLabel(value: string): string {
  if (!value) return "Date non renseignée";
  const date = new Date(`${value}T00:00:00`);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleDateString("fr-FR");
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
      <div className="mx-auto max-w-[1400px] px-6 py-24 lg:px-10 lg:py-32">
        <p className="mb-4 text-[12px] font-semibold uppercase tracking-[0.28em] text-gold">Vidéos</p>
        <h2 id="videos-title" className="text-4xl font-light tracking-tight lg:text-5xl">Nos vidéos</h2>
        <p className="mt-6 max-w-xl text-lg font-light text-white/70">
          Découvrez nos voitures en vidéo. Cliquez sur une vidéo pour la regarder sur Facebook.
        </p>

        {loading && <p role="status" className="mt-10 text-white/70">Chargement des vidéos…</p>}
        {error && <p role="alert" className="mt-10 text-red-200">{error}</p>}
        {!loading && !error && videos.length === 0 && (
          <p className="mt-10 text-white/70">Aucune vidéo disponible pour le moment.</p>
        )}
        {ignored > 0 && (
          <p role="alert" className="mt-6 text-sm text-red-200">
            {ignored} lien(s) vidéo ignoré(s) : URL Base64 invalide ou non Facebook.
          </p>
        )}

        {videos.length > 0 && (
          <div className="mt-14 grid gap-8 sm:grid-cols-2 xl:grid-cols-3">
            {visibleVideos.map((video) => {
              const embed = `https://www.facebook.com/plugins/video.php?${new URLSearchParams({ href: video.url, show_text: "false" })}`;
              return (
                <a
                  key={video.id}
                  href={video.url}
                  target="_blank"
                  rel="noopener noreferrer"
                  aria-label="Regarder cette vidéo sur Facebook"
                  className="group block bg-white text-ink transition-transform duration-300 hover:-translate-y-1"
                >
                  <div className="relative grid aspect-video place-items-center overflow-hidden bg-gradient-to-br from-navy via-brand to-gold">
                    <iframe
                      src={embed}
                      title="Aperçu vidéo Facebook"
                      loading="lazy"
                      tabIndex={-1}
                      aria-hidden="true"
                      referrerPolicy="strict-origin-when-cross-origin"
                      className="pointer-events-none absolute inset-0 h-full w-full border-0"
                    />
                    <span className="relative grid h-16 w-16 place-items-center rounded-full bg-white/95 text-brand shadow-lg" aria-hidden="true">
                      <svg viewBox="0 0 24 24" width="26" height="26" fill="currentColor" className="ml-1"><path d="M8 5v14l11-7z" /></svg>
                    </span>
                  </div>
                  <div className="p-6">
                    <strong className="block text-lg font-medium text-navy">Vidéo Facebook</strong>
                    <time dateTime={video.date} className="mt-1 block text-sm text-muted">{dateLabel(video.date)}</time>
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
              className="border border-gold px-6 py-3 font-semibold text-gold transition-colors hover:bg-gold hover:text-navy"
            >
              Voir plus
            </Link>
          </div>
        )}
      </div>
    </section>
  );
}
