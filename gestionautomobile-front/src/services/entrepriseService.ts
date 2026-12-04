import type { Entreprise, EntrepriseInput } from "../types/Entreprise";
import { api } from "./apiClient";

export async function getEntreprise(): Promise<Entreprise | null> {
  const { data, status } = await api.get<Entreprise | null>("/entreprise");
  return status === 204 ? null : data;
}

export async function saveEntreprise(entreprise: EntrepriseInput): Promise<Entreprise> {
  const { data } = await api.put<Entreprise>("/entreprise", entreprise);
  return data;
}
