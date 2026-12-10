import { Link } from "react-router-dom";
import { useVoitures } from "../../hooks/useVoitures";
import VoitureCard from "../../components/VoitureCard";
import VideoGallery from "../../components/VideoGallery";

const ARGUMENTS = [
  { title: "Véhicules contrôlés", text: "Chaque voiture est vérifiée avant d’être proposée, avec son historique et son état en toute transparence." },
  { title: "Réservation en ligne", text: "Choisissez votre véhicule, réservez-le en quelques clics et suivez la confirmation depuis votre compte." },
  { title: "Un accompagnement humain", text: "Notre équipe répond à vos questions et vous guide de la visite jusqu’à la remise des clés." },
];

export default function HomePage() {
  const { voitures, loading, error } = useVoitures();
  const featured = voitures.slice(0, 3);

  return (
    <main>
      {/* Hero plein écran */}
      <section className="relative flex min-h-screen items-end overflow-hidden bg-deep text-white">
        <div className="absolute inset-0 bg-[radial-gradient(120%_90%_at_75%_20%,#1f4695_0%,#142f66_45%,#0b1a3d_100%)]" />
        <svg className="absolute bottom-[8%] right-[-6%] w-[78%] max-w-[1100px] text-white/[0.07]" viewBox="0 0 120 48"
          fill="none" stroke="currentColor" strokeWidth="0.5" aria-hidden="true">
          <path d="M6 34h108M10 34l5-14 14-6h44l16 10 18 4v6" /><circle cx="32" cy="36" r="6" /><circle cx="90" cy="36" r="6" />
        </svg>
        <div className="relative mx-auto w-full max-w-[1400px] px-6 pb-24 lg:px-10 lg:pb-32">
          <p className="mb-6 text-[12px] font-semibold uppercase tracking-[0.34em] text-gold">Ride Korea</p>
          <h1 className="max-w-4xl text-5xl font-light leading-[1.05] tracking-tight sm:text-6xl lg:text-8xl">
            La voiture qui<br />vous ressemble.
          </h1>
          <p className="mt-8 max-w-xl text-lg font-light text-white/75">
            Une sélection de véhicules soigneusement choisis, à découvrir et à réserver en ligne.
          </p>
          <div className="mt-12 flex flex-wrap gap-4">
            <Link to="/voitures" className="bg-white px-8 py-4 text-[12px] font-semibold uppercase tracking-[0.18em] text-navy transition-colors hover:bg-gold hover:text-white">
              Découvrir nos voitures
            </Link>
          </div>
        </div>
        <span className="absolute bottom-6 left-1/2 hidden -translate-x-1/2 text-[10px] uppercase tracking-[0.3em] text-white/50 lg:block">Défiler</span>
      </section>

      {/* Sélection */}
      <section className="mx-auto max-w-[1400px] px-6 py-24 lg:px-10 lg:py-32">
        <div className="mb-14 flex flex-wrap items-end justify-between gap-6">
          <div>
            <p className="mb-4 text-[12px] font-semibold uppercase tracking-[0.28em] text-gold">Sélection</p>
            <h2 className="text-4xl font-light tracking-tight text-navy lg:text-5xl">À la une</h2>
          </div>
          <Link to="/voitures" className="text-[12px] font-semibold uppercase tracking-[0.18em] text-brand hover:text-navy">
            Toutes les voitures →
          </Link>
        </div>
        {loading && <p role="status" className="text-muted">Chargement des voitures…</p>}
        {error && <p role="alert" className="text-red-700">{error}</p>}
        {!loading && !error && featured.length === 0 && <p className="text-muted">Aucune voiture n’est disponible pour le moment.</p>}
        {featured.length > 0 && (
          <div className="grid gap-8 md:grid-cols-2 xl:grid-cols-3">
            {featured.map((voiture) => <VoitureCard key={voiture.id} voiture={voiture} />)}
          </div>
        )}
      </section>

      {/* Vidéos Facebook */}
      <VideoGallery limit={6} showMoreHref="/videos" />

      {/* Arguments */}
      <section className="mx-auto max-w-[1400px] px-6 py-24 lg:px-10 lg:py-32">
        <p className="mb-4 text-[12px] font-semibold uppercase tracking-[0.28em] text-gold">Pourquoi nous</p>
        <h2 className="mb-16 max-w-2xl text-4xl font-light tracking-tight text-navy lg:text-5xl">Acheter en confiance.</h2>
        <div className="grid gap-12 md:grid-cols-3">
          {ARGUMENTS.map((item, index) => (
            <div key={item.title} className="border-t border-navy pt-6">
              <span className="text-sm font-semibold tracking-[0.2em] text-gold">0{index + 1}</span>
              <h3 className="mt-4 text-xl font-medium text-navy">{item.title}</h3>
              <p className="mt-3 leading-relaxed text-muted">{item.text}</p>
            </div>
          ))}
        </div>
      </section>

      {/* Appel à l'action */}
      <section className="border-t border-line bg-white">
        <div className="mx-auto flex max-w-[1400px] flex-wrap items-center justify-between gap-8 px-6 py-16 lg:px-10">
          <h2 className="max-w-xl text-3xl font-light tracking-tight text-navy lg:text-4xl">Une question ? Notre équipe vous répond.</h2>
          <div className="flex flex-wrap gap-4">
            <Link to="/messages" className="bg-navy px-8 py-4 text-[12px] font-semibold uppercase tracking-[0.18em] text-white transition-colors hover:bg-brand">Nous contacter</Link>
            <Link to="/faq" className="border border-navy px-8 py-4 text-[12px] font-semibold uppercase tracking-[0.18em] text-navy transition-colors hover:bg-navy hover:text-white">Voir la FAQ</Link>
          </div>
        </div>
      </section>
    </main>
  );
}
