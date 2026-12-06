import type { ReactNode } from "react";

interface Props {
  eyebrow: string;
  title: string;
  children?: ReactNode;
}

/** En-tête de page du site public : petit libellé doré, grand titre léger. */
export default function PageHeading({ eyebrow, title, children }: Props) {
  return (
    <header className="mx-auto max-w-[1400px] px-6 pb-10 pt-14 lg:px-10 lg:pb-14 lg:pt-20">
      <p className="mb-4 text-[12px] font-semibold uppercase tracking-[0.28em] text-gold">{eyebrow}</p>
      <h1 className="text-4xl font-light tracking-tight text-navy sm:text-5xl lg:text-6xl">{title}</h1>
      {children && <p className="mt-5 max-w-2xl text-lg font-light text-muted">{children}</p>}
    </header>
  );
}
