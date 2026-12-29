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

  const linkTone = overHero ? "text-white/90 hover:text-white" : "text-ink hover:text-brand";

  return (
    <>
      <header
        className={`fixed inset-x-0 top-0 z-50 transition-colors duration-300 ${
          overHero ? "bg-transparent" : "border-b border-line bg-white/95 backdrop-blur"
        }`}
      >
        <div className="mx-auto flex h-[68px] max-w-[1400px] items-center justify-between px-6 lg:px-10">
          <Logo light={overHero} />

          <nav className="hidden items-center gap-9 lg:flex" aria-label="Navigation principale">
            {NAV.map((item) => (
              <NavLink
                key={item.to}
                to={item.to}
                className={({ isActive }) =>
                  `text-[13px] font-medium uppercase tracking-[0.14em] transition-colors ${linkTone} ${isActive ? "underline decoration-gold decoration-2 underline-offset-[10px]" : ""}`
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
                    <Link to={landingPath(user)} className={`text-[13px] font-medium uppercase tracking-[0.14em] ${linkTone}`}>
                      Administration
                    </Link>
                  )}
                  <button type="button" onClick={() => void logout()}
                    className={`text-[13px] font-medium uppercase tracking-[0.14em] ${linkTone}`}>
                    Déconnexion
                  </button>
                </>
              ) : (
                <Link to="/login" className={`text-[13px] font-medium uppercase tracking-[0.14em] ${linkTone}`}>
                  Connexion
                </Link>
              )}
              <Link
                to="/reservation"
                className={`border px-5 py-2.5 text-[12px] font-semibold uppercase tracking-[0.16em] transition-colors ${
                  overHero ? "border-white text-white hover:bg-white hover:text-navy" : "border-navy bg-navy text-white hover:bg-brand hover:border-brand"
                }`}
              >
                Réserver
              </Link>
            </div>
            <button
              type="button"
              className={`grid h-10 w-10 place-items-center lg:hidden ${overHero ? "text-white" : "text-navy"}`}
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
        <div className="fixed inset-0 z-40 flex flex-col bg-deep px-6 pt-24 pb-10 text-white lg:hidden">
          <nav className="flex flex-col gap-1" aria-label="Menu mobile">
            {[...NAV, { label: "Réserver", to: "/reservation" }].map((item) => (
              <Link key={item.to} to={item.to} onClick={() => setOpen(false)}
                className="border-b border-white/10 py-4 text-3xl font-light tracking-tight">
                {item.label}
              </Link>
            ))}
          </nav>
          <div className="mt-auto flex flex-col gap-3 text-sm uppercase tracking-[0.16em]">
            {user ? (
              <>
                {isStaff && <Link to={landingPath(user)} onClick={() => setOpen(false)}>Administration</Link>}
                <button type="button" className="text-left uppercase tracking-[0.16em]" onClick={() => { setOpen(false); void logout(); }}>Déconnexion</button>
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
      <div className="mx-auto grid max-w-[1400px] gap-12 px-6 py-16 lg:grid-cols-[1.4fr_1fr_1fr_1fr] lg:px-10">
        <div>
          <Logo light />
          <p className="mt-6 max-w-sm text-sm leading-relaxed text-white/60">
            Des véhicules sélectionnés, contrôlés et présentés en toute transparence. Trouvez la voiture qui vous ressemble.
          </p>
        </div>
        <FooterCol title="Découvrir" links={[["Nos voitures", "/voitures"], ["Réserver", "/reservation"]]} />
        <FooterCol title="Aide" links={[["FAQ", "/faq"], ["Nous contacter", "/messages"]]} />
        <FooterCol title="Compte" links={[["Connexion", "/login"], ["Inscription", "/register"]]} />
      </div>
      <div className="border-t border-white/10">
        <p className="mx-auto max-w-[1400px] px-6 py-6 text-xs tracking-wide text-white/50 lg:px-10">
          © {new Date().getFullYear()} Ride Korea. Tous droits réservés.
        </p>
      </div>
    </footer>
  );
}

function FooterCol({ title, links }: { title: string; links: [string, string][] }) {
  return (
    <div>
      <h2 className="mb-5 text-[12px] font-semibold uppercase tracking-[0.2em] text-gold">{title}</h2>
      <ul className="space-y-3 text-sm">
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
      <div className={`flex-1 ${hero ? "" : "pt-[68px]"}`}>
        <Outlet />
      </div>
      <Footer />
    </div>
  );
}
