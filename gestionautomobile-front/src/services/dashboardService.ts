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
      "Le backend ne confirme pas la période demandée. Redémarrez Spring Boot avec le code à jour.",
    );
  }
  if (month === undefined && year === undefined && (data.mois != null || data.annee != null)) {
    throw new Error("Le backend a renvoyé des statistiques filtrées au lieu des totaux globaux.");
  }

  return data;
}
