import type { Reservation } from "../types/Reservation";
import { api } from "./apiClient";

export async function getPendingReservations(): Promise<Reservation[]> {
  const { data } = await api.get<Reservation[]>("/reservations/non-confirmees");
  return data;
}
