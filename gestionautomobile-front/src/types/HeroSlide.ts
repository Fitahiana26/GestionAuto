/** Image du carrousel de la page d'accueil. */
export interface HeroSlide {
  /** De 1 à 5. */
  position: number;
  imageUrl: string;
  label: string | null;
  title: string | null;
  subtitle: string | null;
  carId: string | null;
}

export interface HeroSlideForm {
  label: string;
  title: string;
  subtitle: string;
  carId: string;
}
