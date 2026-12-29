import type { HeroSlide } from "../types/HeroSlide";

/** Textes affichés sur l'accueil tant qu'aucun titre n'est saisi dans Paramètres → Images d'accueil. */
export const DEFAULT_HERO_TITLE = "PLUG INN FAST CHARGE";
export const DEFAULT_HERO_TEXT = "Notre réseau de stations de recharge ultra-rapide toutes marques";

/** Un titre saisi sans explication reste seul : l'explication par défaut ne le concerne pas. */
export function heroText(slide: Pick<HeroSlide, "title" | "subtitle">): { title: string; text: string | null } {
  return {
    title: slide.title || DEFAULT_HERO_TITLE,
    text: slide.subtitle || (slide.title ? null : DEFAULT_HERO_TEXT),
  };
}
