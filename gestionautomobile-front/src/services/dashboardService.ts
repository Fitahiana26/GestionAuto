import { api } from "./apiClient";
import type { DashboardStats } from "../types/DashboardStats";

export async function getDashboardStats(month?: number, year?: number): Promise<DashboardStats> {
  const params = month === undefined || year === undefined ? undefined : { month, year };
  const { data } = await api.get<DashboardStats>("/dashboard/stats", {
    params,
  });

  if (
    month !== undefined &&
    year !== undefined &&
    (data.mois !== month || data.annee !== year)
  ) {
    throw new Error(
      "Les statistiques reçues ne correspondent pas à la période demandée. Réessayez plus tard.",
    );
  }
  if (month === undefined && year === undefined && (data.mois != null || data.annee != null)) {
    throw new Error("Les statistiques reçues ne correspondent pas aux totaux demandés. Réessayez plus tard.");
  }

  return data;
}
