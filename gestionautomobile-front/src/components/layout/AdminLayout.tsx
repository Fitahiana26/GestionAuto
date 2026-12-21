import { useState } from "react";
import type { ReactNode } from "react";
import { Link, NavLink, Outlet, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../../hooks/useAuth";
import "./AdminLayout.css";

function Icon({ children }: { children: ReactNode }) {
  return (
    <svg className="adm-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor"
      strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      {children}
    </svg>
  );
}

const NAV: { label: string; to: string; icon: ReactNode; children?: { label: string; to: string }[] }[] = [
  { label: "Tableau de bord", to: "/admin/dashboard", icon: <><rect x="3" y="3" width="7" height="9" rx="1" /><rect x="14" y="3" width="7" height="5" rx="1" /><rect x="14" y="12" width="7" height="9" rx="1" /><rect x="3" y="16" width="7" height="5" rx="1" /></> },
  { label: "Voitures", to: "/admin/voitures", icon: <><path d="M5 17h14M3 13l2-6h14l2 6v4H3z" /><circle cx="7.5" cy="17" r="1.5" /><circle cx="16.5" cy="17" r="1.5" /></> },
  { label: "Importer des voitures", to: "/admin/import-voitures", icon: <><path d="M12 3v12M7 10l5 5 5-5M4 20h16" /></> },
  {
    label: "Réservations",
    to: "/admin/reservations",
    icon: <><rect x="3" y="5" width="18" height="16" rx="2" /><path d="M16 3v4M8 3v4M3 11h18" /></>,
    children: [
      { label: "Non confirmées", to: "/admin/reservations/non-confirmees" },
      { label: "Avec acompte", to: "/admin/reservations/avec-acompte" },
      { label: "Nouvelle réservation", to: "/admin/reservations/nouvelle" },
    ],
  },
  { label: "Vente et paiements", to: "/admin/ventes-paiements", icon: <><path d="M6 6h15l-2 9H8zM6 6L5 3H2" /><circle cx="9" cy="20" r="1" /><circle cx="18" cy="20" r="1" /></> },
  { label: "Paiements", to: "/admin/paiement", icon: <><rect x="2" y="5" width="20" height="14" rx="2" /><path d="M2 10h20" /></> },
  { label: "Dépenses", to: "/admin/depenses", icon: <><rect x="2" y="5" width="20" height="14" rx="2" /><path d="M2 10h20" /></> },
  { label: "Messages", to: "/admin/messages", icon: <><path d="M21 12a8 8 0 0 1-11.6 7.1L4 20l1-4.6A8 8 0 1 1 21 12z" /></> },
  { label: "Vidéos", to: "/admin/medias/videos", icon: <><rect x="3" y="5" width="18" height="14" rx="2" /><path d="M10 9l5 3-5 3z" /></> },
  { label: "FAQ", to: "/admin/faq", icon: <><circle cx="12" cy="12" r="9" /><path d="M9.8 9a2.3 2.3 0 1 1 3.6 1.9c-.9.6-1.4 1.1-1.4 2.1M12 17h.01" /></> },
  { label: "Stock", to: "/admin/stock", icon: <><path d="M4 7l8-4 8 4-8 4z" /><path d="M4 7v10l8 4 8-4V7M12 11v10" /></> },

  {
    label: "Paramètres",
    to: "/admin/parametres",
    icon: <><circle cx="12" cy="12" r="3" /><path d="M19.4 15a1.7 1.7 0 0 0 .3 1.9l.1.1-1.7 1.7-.1-.1a1.7 1.7 0 0 0-1.9-.3 1.7 1.7 0 0 0-1 1.5v.2h-2.4v-.2a1.7 1.7 0 0 0-1-1.5 1.7 1.7 0 0 0-1.9.3l-.1.1L8 17l.1-.1a1.7 1.7 0 0 0 .3-1.9 1.7 1.7 0 0 0-1.5-1H6.7v-2.4h.2a1.7 1.7 0 0 0 1.5-1 1.7 1.7 0 0 0-.3-1.9L8 8.6l1.7-1.7.1.1a1.7 1.7 0 0 0 1.9.3 1.7 1.7 0 0 0 1-1.5v-.2h2.4v.2a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.9-.3l.1-.1 1.7 1.7-.1.1a1.7 1.7 0 0 0-.3 1.9 1.7 1.7 0 0 0 1.5 1h.2V14h-.2a1.7 1.7 0 0 0-1.5 1z" /></>
  }
];

export default function AdminLayout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [open, setOpen] = useState(false);
  const [collapsed, setCollapsed] = useState(() => localStorage.getItem("adminSidebarCollapsed") === "1");

  // Bureau : réduit/déplie la barre. Mobile : ouvre/ferme le menu en tiroir.
  function toggleSidebar() {
    if (window.matchMedia("(max-width: 900px)").matches) {
      setOpen((value) => !value);
      return;
    }
    setCollapsed((value) => {
      localStorage.setItem("adminSidebarCollapsed", value ? "0" : "1");
      return !value;
    });
  }

  const current = NAV.find((item) => location.pathname.startsWith(item.to));
  const fullName = [user?.firstName, user?.name].filter(Boolean).join(" ") || "Administrateur";
  const initials = fullName.split(" ").map((part) => part[0]).slice(0, 2).join("").toUpperCase();

  async function handleLogout() {
    await logout();
    navigate("/admin", { replace: true });
  }

  return (
    <div className={`adm-shell${collapsed ? " adm-shell--collapsed" : ""}`}>
      <aside className={`adm-sidebar${open ? " adm-sidebar--open" : ""}`}>
        <Link to="/admin/dashboard" className="adm-brand">
          <span className="adm-brand-mark">G</span>
          <span>GestionAuto</span>
        </Link>
        <nav className="adm-nav" aria-label="Navigation administration">
          {NAV.map((item) => item.children ? (
            <div
              key={item.to}
              className={`adm-nav-group${location.pathname.startsWith(item.to) ? " is-active" : ""}`}
            >
              <div className="adm-link adm-link--group" title={item.label}>
                <Icon>{item.icon}</Icon>
                <span>{item.label}</span>
              </div>
              <div className="adm-subnav">
                {item.children.map((child) => (
                  <NavLink
                    key={child.to}
                    to={child.to}
                    className="adm-sub-link"
                    title={child.label}
                    onClick={() => setOpen(false)}
                  >
                    {child.label}
                  </NavLink>
                ))}
              </div>
            </div>
          ) : (
            <NavLink key={item.to} to={item.to} className="adm-link" title={item.label} onClick={() => setOpen(false)}>
              <Icon>{item.icon}</Icon>
              <span>{item.label}</span>
            </NavLink>
          ))}
        </nav>
        <div className="adm-sidebar-foot">
          <Link to="/home" className="adm-link" title="Voir le site">
            <Icon><path d="M3 11l9-8 9 8M5 10v10h14V10" /></Icon>
            <span>Voir le site</span>
          </Link>
          <div className="adm-user">
            <span className="adm-avatar">{initials || "A"}</span>
            <span className="adm-user-text">
              <strong>{fullName}</strong>
              <small>{user?.email}</small>
            </span>
          </div>
        </div>
      </aside>
      {open && <button type="button" className="adm-backdrop" aria-label="Fermer le menu" onClick={() => setOpen(false)} />}

      <div className="adm-main">
        <header className="adm-topbar">
          <button type="button" className="adm-burger" aria-label="Afficher ou masquer le menu" aria-expanded={!collapsed} onClick={toggleSidebar}>
            <Icon><path d="M4 6h16M4 12h16M4 18h16" /></Icon>
          </button>
          <nav className="adm-crumbs" aria-label="Fil d'Ariane">
            <span>Administration</span>
            <span aria-hidden="true">›</span>
            <strong>{current?.label ?? "Page"}</strong>
          </nav>
          <div className="adm-topbar-right">
            <span className="adm-avatar adm-avatar--sm">{initials || "A"}</span>
            <button type="button" className="adm-logout" onClick={() => void handleLogout()}>
              Déconnexion
            </button>
          </div>
        </header>
        <div className="adm-content">
          <Outlet />
        </div>
      </div>
    </div>
  );
}
