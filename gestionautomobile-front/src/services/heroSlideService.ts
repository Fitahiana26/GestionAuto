import { api } from "./apiClient";
import type { HeroSlide, HeroSlideForm } from "../types/HeroSlide";

export async function getHeroSlides(): Promise<HeroSlide[]> {
  const { data } = await api.get<HeroSlide[]>("/hero-slides");
  return data;
}

/** Sans `image`, l'image actuelle est gardée. */
export async function saveHeroSlide(position: number, form: HeroSlideForm, image: File | null): Promise<HeroSlide> {
  const body = new FormData();
  Object.entries(form).forEach(([name, value]) => body.append(name, value));
  if (image) body.append("image", image);
  const { data } = await api.put<HeroSlide>(`/hero-slides/${position}`, body, {
    headers: { "Content-Type": "multipart/form-data" },
  });
  return data;
}

export async function deleteHeroSlide(position: number): Promise<void> {
  await api.delete(`/hero-slides/${position}`);
}
