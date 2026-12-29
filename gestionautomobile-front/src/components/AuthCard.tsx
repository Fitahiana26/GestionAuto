import type { ReactNode } from "react";

interface Props {
  eyebrow: string;
  title: string;
  children: ReactNode;
  /** Plein écran (page de connexion administrateur, hors habillage du site). */
  standalone?: boolean;
}

/** Cadre commun des pages de connexion et d'inscription. */
export default function AuthCard({ eyebrow, title, children, standalone = false }: Props) {
  return (
    <main className={`${standalone ? "fo grid min-h-screen" : "grid min-h-[calc(100vh-72px)]"} bg-white lg:grid-cols-2`}>
      <div className="relative hidden flex-col justify-end overflow-hidden bg-[linear-gradient(160deg,#1f4695_0%,#142f66_48%,#0b1a3d_100%)] p-14 text-white lg:flex">
        <svg className="absolute -right-24 top-[16%] w-[120%] text-white/10" viewBox="0 0 120 48"
          fill="none" stroke="currentColor" strokeWidth="0.5" aria-hidden="true">
          <path d="M6 34h108M10 34l5-14 14-6h44l16 10 18 4v6" /><circle cx="32" cy="36" r="6" /><circle cx="90" cy="36" r="6" />
        </svg>
        <p className="relative max-w-md text-4xl font-semibold leading-tight tracking-tight">
          {standalone ? "Gérez le stock, les réservations et les ventes." : "La voiture qui vous ressemble."}
        </p>
        <p className="relative mt-4 max-w-md text-[17px] leading-relaxed text-white/80">
          {standalone
            ? "Espace réservé au personnel."
            : "Connectez-vous pour réserver un véhicule et envoyer un message à notre équipe."}
        </p>
      </div>
      <div className="grid place-items-center px-6 py-14">
        <div className="w-full max-w-[420px]">
          <p className="mb-2 text-[15px] font-medium text-gold-dark">{eyebrow}</p>
          <h1 className="fo-title mb-8 !text-[32px]">{title}</h1>
          {children}
        </div>
      </div>
    </main>
  );
}

export const fieldClass = "fo-field";
export const primaryButtonClass = "fo-btn mt-3 w-full";
