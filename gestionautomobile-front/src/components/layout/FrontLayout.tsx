import { useEffect, useState } from "react";
import { Link, NavLink, Outlet, useLocation } from "react-router-dom";
import { useAuth } from "../../hooks/useAuth";
import { landingPath } from "../../utils/permissions";

const NAV = [
  { label: "Nos voitures", to: "/voitures" },
  { label: "FAQ", to: "/faq" },
  { label: "Contact", to: "/messages" },
];

export function Logo({ light = false }: { light?: boolean }) {
  return (
    <Link to="/home" className="flex items-center gap-3" aria-label="Ride Korea, accueil">
      <span className={`grid h-9 w-9 place-items-center border text-sm font-semibold tracking-wider ${light ? "border-white text-white" : "border-navy text-navy"}`}>
        RK
      </span>
      <span className={`text-[15px] font-medium uppercase tracking-[0.28em] ${light ? "text-white" : "text-navy"}`}>
        Ride Korea
      </span>
    </Link>
  );
}

function Header() {
  const { user, isStaff, logout } = useAuth();
  const { pathname } = useLocation();
  const [scrolled, setScrolled] = useState(false);
  const [open, setOpen] = useState(false);
  const overHero = pathname === "/home" && !scrolled && !open;

  useEffect(() => {
    const onScroll = () => setScrolled(window.scrollY > 24);
    onScroll();
    window.addEventListener("scroll", onScroll, { passive: true });
    return () => window.removeEventListener("scroll", onScroll);
  }, []);

  const linkTone = overHero ? "text-white hover:text-white/75" : "text-ink hover:text-brand";

  return (
    <>
      <header
        className={`fixed inset-x-0 top-0 z-50 transition-colors duration-300 ${
          overHero ? "bg-gradient-to-b from-deep/70 to-transparent" : "border-b border-line bg-white"
        }`}
      >
        <div className="fo-wrap flex h-[72px] items-center justify-between gap-6">
          <Logo light={overHero} />

          <nav className="hidden h-full items-center gap-8 lg:flex" aria-label="Navigation principale">
            {NAV.map((item) => (
              <NavLink
                key={item.to}
                to={item.to}
                className={({ isActive }) =>
                  `flex h-full items-center border-b-[3px] pt-[3px] text-[15px] font-medium transition-colors ${linkTone} ${isActive ? "border-gold" : "border-transparent"}`
                }
              >
                {item.label}
              </NavLink>
            ))}
          </nav>

          <div className="flex items-center gap-4">
            <div className="hidden items-center gap-5 lg:flex">
              {user ? (
                <>
                  {isStaff && (
                    <Link to={landingPath(user)} className={`text-[15px] font-medium transition-colors ${linkTone}`}>
                      Administration
                    </Link>
                  )}
                  <button type="button" onClick={() => void logout()}
                    className={`text-[15px] font-medium transition-colors ${linkTone}`}>
                    Déconnexion
                  </button>
                </>
              ) : (
                <Link to="/login" className={`text-[15px] font-medium transition-colors ${linkTone}`}>
                  Connexion
                </Link>
              )}
              <Link
                to="/reservation"
                className={`fo-btn !min-h-11 !px-5 !py-2 ${overHero ? "fo-btn--light" : ""}`}
              >
                Réserver
              </Link>
            </div>
            <button
              type="button"
              className={`grid h-11 w-11 place-items-center lg:hidden ${overHero ? "text-white" : "text-navy"}`}
              aria-label={open ? "Fermer le menu" : "Ouvrir le menu"}
              aria-expanded={open}
              onClick={() => setOpen((v) => !v)}
            >
              <svg viewBox="0 0 24 24" width="26" height="26" fill="none" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" aria-hidden="true">
                {open ? <path d="M5 5l14 14M19 5L5 19" /> : <path d="M3 7h18M3 12h18M3 17h18" />}
              </svg>
            </button>
          </div>
        </div>
      </header>

      {open && (
        <div className="fixed inset-0 z-40 flex flex-col bg-deep overflow-y-auto px-6 pt-24 pb-10 text-white lg:hidden">
          <nav className="flex flex-col gap-1" aria-label="Menu mobile">
            {[...NAV, { label: "Réserver", to: "/reservation" }].map((item) => (
              <Link key={item.to} to={item.to} onClick={() => setOpen(false)}
                className="border-b border-white/15 py-4 text-2xl font-semibold tracking-tight">
                {item.label}
              </Link>
            ))}
          </nav>
          <div className="mt-auto flex flex-col gap-1 pt-8 text-[17px] font-medium [&>*]:py-2.5">
            {user ? (
              <>
                {isStaff && <Link to={landingPath(user)} onClick={() => setOpen(false)}>Administration</Link>}
                <button type="button" className="text-left" onClick={() => { setOpen(false); void logout(); }}>Déconnexion</button>
              </>
            ) : (
              <Link to="/login" onClick={() => setOpen(false)}>Connexion</Link>
            )}
          </div>
        </div>
      )}
    </>
  );
}

function Footer() {
  return (
    <footer className="bg-deep text-white/80">
      <div className="fo-wrap grid grid-cols-2 gap-x-8 gap-y-12 py-16 lg:grid-cols-[1.6fr_1fr_1fr_1fr] lg:py-20">
        <div className="col-span-2 lg:col-span-1">
          <Logo light />
          <p className="mt-6 max-w-sm text-[15px] leading-relaxed text-white/75">
            Des véhicules sélectionnés, contrôlés et présentés en toute transparence. Trouvez la voiture qui vous ressemble.
          </p>
        </div>
        <FooterCol title="Découvrir" links={[["Nos voitures", "/voitures"], ["Réserver", "/reservation"], ["Vidéos", "/videos"]]} />
        <FooterCol title="Aide" links={[["FAQ", "/faq"], ["Nous contacter", "/messages"]]} />
        <FooterCol title="Compte" links={[["Connexion", "/login"], ["Inscription", "/register"]]} />
      </div>
      <div className="border-t border-white/10">
        <p className="fo-wrap py-6 text-sm text-white/65">
          © {new Date().getFullYear()} Ride Korea. Tous droits réservés.
        </p>
      </div>
    </footer>
  );
}

function FooterCol({ title, links }: { title: string; links: [string, string][] }) {
  return (
    <div>
      <h2 className="mb-5 text-[15px] font-semibold text-white">{title}</h2>
      <ul className="space-y-3 text-[15px]">
        {links.map(([label, to]) => (
          <li key={to}><Link to={to} className="transition-colors hover:text-white">{label}</Link></li>
        ))}
      </ul>
    </div>
  );
}

/** Habillage du site public : en-tête, contenu, pied de page. */
export default function FrontLayout() {
  const { pathname } = useLocation();
  // Revient en haut de page à chaque navigation.
  useEffect(() => {
    window.scrollTo(0, 0);
  }, [pathname]);
  const hero = pathname === "/home";

  return (
    <div className="fo flex min-h-screen flex-col">
      <Header />
      <div className={`flex-1 ${hero ? "" : "pt-[72px]"}`}>
        <Outlet />
      </div>
      <Footer />
    </div>
  );
}
