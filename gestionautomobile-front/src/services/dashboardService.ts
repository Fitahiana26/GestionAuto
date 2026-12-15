// Adapte l’import de l’instance axios et les URLs à ton service existant.
import { api } from "./apiClient";
import type { DashboardSeriesPoint, DashboardStats } from "../types/DashboardStats";
import type { DateRange, Granularity } from "../utils/periode";

export async function getDashboardStats(range: DateRange): Promise<DashboardStats> {
  const { data } = await api.get<DashboardStats>("/dashboard/stats", {
    params: { from: range.from, to: range.to },
  });
  return data;
}

export async function getDashboardSeries(
  range: DateRange,
  groupBy: Granularity
): Promise<DashboardSeriesPoint[]> {
  const { data } = await api.get<DashboardSeriesPoint[]>("/dashboard/series", {
    params: { from: range.from, to: range.to, groupBy },
  });
  return data;
}
