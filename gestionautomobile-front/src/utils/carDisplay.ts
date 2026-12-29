import type { Car } from "../types/Car";

export type CarShape = "coupe" | "suv" | "hatch" | "pickup";

/** « Marque Modèle », sans répéter la marque quand elle figure déjà dans le modèle. */
export function carTitle(car: Car): string {
  const brand = car.brand?.libelle?.trim() ?? "";
  const model = (car.model || car.nameCar || "").trim();
  if (!model) return brand || "Voiture sans nom";
  return !brand || model.toLowerCase().startsWith(brand.toLowerCase()) ? model : `${brand} ${model}`;
}

export function formatPrice(price: number | null): string {
  return price == null ? "Prix sur demande" : `${Math.round(price).toLocaleString("fr-FR")} Ar`;
}

export function formatMileage(mileage: number | null): string | null {
  return mileage == null ? null : `${Math.round(mileage).toLocaleString("fr-FR")} km`;
}

const COLORS: Record<string, string> = {
  blanc: "#e8ecf1", white: "#e8ecf1", noir: "#2a2e35", black: "#2a2e35",
  gris: "#6b7480", gray: "#6b7480", grey: "#6b7480", argent: "#a9b0ba", silver: "#a9b0ba",
  rouge: "#b91c1c", red: "#b91c1c", bleu: "#1d4ed8", blue: "#1d4ed8",
  vert: "#0f766e", green: "#0f766e", jaune: "#eab308", yellow: "#eab308",
  orange: "#c2410c", marron: "#7a4a2b", brown: "#7a4a2b", beige: "#cdbb98",
};

/** Teinte utilisée pour dessiner la voiture ; gris neutre si la couleur est inconnue. */
export function carColor(car: Car): string {
  const value = car.color?.trim().toLowerCase() ?? "";
  if (/^#[0-9a-f]{6}$/.test(value)) return value;
  return COLORS[value.split(/[\s/-]+/)[0]] ?? "#8a93a0";
}

export function carShape(car: Car): CarShape {
  const text = `${car.category?.libelle ?? ""} ${car.model ?? ""}`.toLowerCase();
  if (/pick.?up|navara|hilux/.test(text)) return "pickup";
  if (/sport|coup[eé]|berline/.test(text)) return "coupe";
  if (/citadine|hatch|swift|yaris/.test(text)) return "hatch";
  return "suv";
}
