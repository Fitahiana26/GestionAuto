import { useEffect, useState } from "react";
import { getHeroSlides } from "../services/heroSlideService";
import type { HeroSlide } from "../types/HeroSlide";

/** Images du carrousel ; null pendant le chargement, liste vide en cas d'erreur. */
export function useHeroSlides(): HeroSlide[] | null {
  const [slides, setSlides] = useState<HeroSlide[] | null>(null);

  useEffect(() => {
    let alive = true;
    getHeroSlides()
      .then((data) => { if (alive) setSlides(data); })
      .catch(() => { if (alive) setSlides([]); });
    return () => { alive = false; };
  }, []);

  return slides;
}
