import { Link } from "react-router-dom";
import { useVoitures } from "../../hooks/useVoitures";
import VoitureCard from "../../components/VoitureCard";
import HeroCarousel from "../../components/HeroCarousel";
import VideoGallery from "../../components/VideoGallery";
import { useCoverPhotos } from "../../hooks/useCoverPhotos";
import { useHeroSlides } from "../../hooks/useHeroSlides";

const ARGUMENTS = [
  { title: "Véhicules contrôlés", text: "Chaque voiture est vérifiée avant d’être proposée, avec son historique et son état en toute transparence." },
  { title: "Réservation en ligne", text: "Choisissez votre véhicule, réservez-le en quelques clics et suivez la confirmation depuis votre compte." },
  { title: "Un accompagnement humain", text: "Notre équipe répond à vos questions et vous guide de la visite jusqu’à la remise des clés." },
];

export default function HomePage() {
  const { voitures, loading, error } = useVoitures();
  const covers = useCoverPhotos();
  const slides = useHeroSlides();
  const featured = voitures.slice(0, 6);
  // La bannière montre une vraie voiture du catalogue : la première qui a une photo.
  const heroCar = voitures.find((voiture) => covers[voiture.id]);
  const heroName = [heroCar?.brand?.libelle, heroCar?.model].filter(Boolean).join(" ");

  return (
    <main>
      {/* Bannière : les images choisies dans Paramètres, sinon une voiture du catalogue. */}
      {slides === null && <div className="min-h-[580px] bg-deep" />}
      {slides && slides.length > 0 && <HeroCarousel slides={slides} voitures={voitures} />}
      {slides?.length === 0 && <section className="relative flex min-h-[min(100svh,920px)] items-end overflow-hidden bg-deep text-white">
        {heroCar ? (
          <img
            src={covers[heroCar.id]}
            alt=""
            fetchPriority="high"
            referrerPolicy="no-referrer"
            className="absolute inset-0 h-full w-full object-cover object-[50%_60%]"
          />
        ) : (
          <>
            <div className="absolute inset-0 bg-[radial-gradient(120%_90%_at_75%_20%,#1f4695_0%,#142f66_45%,#0b1a3d_100%)]" />
            <svg className="absolute bottom-[8%] right-[-6%] w-[78%] max-w-[1100px] text-white/[0.07]" viewBox="0 0 120 48"
              fill="none" stroke="currentColor" strokeWidth="0.5" aria-hidden="true">
              <path d="M6 34h108M10 34l5-14 14-6h44l16 10 18 4v6" /><circle cx="32" cy="36" r="6" /><circle cx="90" cy="36" r="6" />
            </svg>
          </>
        )}
        {/* Voile bleu nuit : le texte reste lisible quelle que soit la photo. */}
        <div className="absolute inset-0 max-lg:bg-[linear-gradient(to_top,rgb(11_26_61/0.96)_0%,rgb(11_26_61/0.82)_48%,transparent_82%)] lg:bg-[linear-gradient(to_top,rgb(11_26_61/0.94)_0%,rgb(11_26_61/0.5)_40%,transparent_74%),linear-gradient(to_right,rgb(11_26_61/0.7)_0%,transparent_58%)]" />
        <div className="fo-wrap relative flex flex-wrap items-end justify-between gap-x-12 gap-y-8 pb-14 pt-40 lg:pb-20">
          <div>
            <h1 className="max-w-3xl text-[clamp(40px,6.4vw,84px)] font-bold leading-[1.02] tracking-[-0.035em] text-balance">
              La voiture qui vous ressemble.
            </h1>
            <p className="mt-5 max-w-xl text-lg leading-relaxed text-white/90">
              Une sélection de véhicules soigneusement choisis, à découvrir et à réserver en ligne.
            </p>
            <div className="mt-8 flex flex-wrap gap-3">
              <Link to="/voitures" className="fo-btn fo-btn--light">Découvrir nos voitures</Link>
              <Link to="/reservation" className="fo-btn fo-btn--ghost">Réserver un véhicule</Link>
            </div>
          </div>
          {heroCar && heroName && (
            <Link to={`/voitures/${encodeURIComponent(heroCar.id)}`} className="group border-l-2 border-gold pl-4">
              <span className="block text-lg font-semibold">{heroName}</span>
              <span className="text-[15px] text-white/85 group-hover:underline group-hover:underline-offset-4">Voir ce véhicule</span>
            </Link>
          )}
        </div>
      </section>}

      {/* Véhicules disponibles */}
      <section className="parking">
        <div className="fo-wrap">
          <div className="pk-head">
            <h2 className="pk-title">Nos véhicules à la une</h2>
            <Link to="/voitures" className="pk-btn pk-btn--line">Voir toutes les voitures</Link>
          </div>
          <div className="pk-aisle" aria-hidden="true" />
          {loading && <p role="status" className="pk-gap">Chargement des voitures…</p>}
          {error && <p role="alert" className="fo-error pk-gap">{error}</p>}
          {!loading && !error && featured.length === 0 && <p className="pk-gap">Aucune voiture n’est disponible pour le moment.</p>}
          {featured.length > 0 && (
            <div className="pk-lot">
              {featured.map((voiture) => <VoitureCard key={voiture.id} voiture={voiture} photo={covers[voiture.id]} />)}
            </div>
          )}
        </div>
      </section>

      {/* Arguments */}
      <section className="border-y border-line bg-white">
        <div className="fo-wrap grid gap-10 py-16 lg:grid-cols-[1fr_2fr] lg:gap-16 lg:py-24">
          <h2 className="fo-title">Acheter en confiance</h2>
          <div className="divide-y divide-line">
            {ARGUMENTS.map((item) => (
              <div key={item.title} className="grid gap-2 py-6 first:pt-0 last:pb-0 sm:grid-cols-[1fr_1.6fr] sm:gap-8">
                <h3 className="text-xl font-semibold tracking-tight text-navy">{item.title}</h3>
                <p className="leading-relaxed text-muted">{item.text}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* Vidéos Facebook */}
      <VideoGallery limit={6} showMoreHref="/videos" />

      {/* Appel à l'action */}
      <section className="bg-white">
        <div className="fo-wrap flex flex-wrap items-center justify-between gap-8 py-14 lg:py-20">
          <h2 className="fo-title max-w-xl">Une question ? Notre équipe vous répond.</h2>
          <div className="flex flex-wrap gap-3">
            <Link to="/messages" className="fo-btn">Nous contacter</Link>
            <Link to="/faq" className="fo-btn fo-btn--outline">Voir la FAQ</Link>
          </div>
        </div>
      </section>
    </main>
  );
}
