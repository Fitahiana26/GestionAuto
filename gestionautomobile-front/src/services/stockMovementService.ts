import type { StockMovement } from "../types/StockMovement";
import { api } from "./apiClient";

export async function getStockMovements(): Promise<StockMovement[]> {
  const { data } = await api.get<StockMovement[]>("/stock-movements/historique");
  return data;
}
