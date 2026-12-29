import type { ReactNode } from "react";

interface Props {
  eyebrow: string;
  title: string;
  children?: ReactNode;
}

/** En-tête de page du site public : bandeau blanc, grand titre, texte d'introduction. */
export default function PageHeading({ eyebrow, title, children }: Props) {
  return (
    <header className="border-b border-line bg-white">
      <div className="fo-wrap py-10 lg:py-14">
        <p className="mb-2 text-[15px] font-medium text-gold-dark">{eyebrow}</p>
        <h1 className="fo-title">{title}</h1>
        {children && <p className="mt-3 max-w-2xl text-[17px] leading-relaxed text-muted">{children}</p>}
      </div>
    </header>
  );
}
