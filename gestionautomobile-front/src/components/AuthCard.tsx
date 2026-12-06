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
    <main className={`${standalone ? "fo grid min-h-screen" : "grid min-h-[calc(100vh-68px)]"} place-items-center bg-mist px-6 py-16`}>
      <div className="w-full max-w-md bg-white p-8 shadow-[0_18px_50px_-24px_rgba(20,47,102,0.35)] sm:p-12">
        <p className="mb-3 text-[12px] font-semibold uppercase tracking-[0.28em] text-gold">{eyebrow}</p>
        <h1 className="mb-8 text-3xl font-light tracking-tight text-navy">{title}</h1>
        {children}
      </div>
    </main>
  );
}

export const fieldClass =
  "w-full border-0 border-b border-line bg-transparent px-0 py-3 text-base text-ink outline-none transition-colors placeholder:text-muted/70 focus:border-navy focus-visible:outline-none";
export const primaryButtonClass =
  "mt-4 w-full bg-navy px-8 py-4 text-[12px] font-semibold uppercase tracking-[0.18em] text-white transition-colors hover:bg-brand disabled:cursor-wait disabled:opacity-60";
