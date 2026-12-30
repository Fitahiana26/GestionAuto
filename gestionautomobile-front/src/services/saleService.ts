import type { Reservation } from "../types/Reservation";
import type { Sale } from "../types/Sale";
import { api } from "./apiClient";

export async function getReservation(reservationId: string): Promise<Reservation> {
  const { data } = await api.get<Reservation>(`/reservations/${encodeURIComponent(reservationId)}`);
  return data;
}

export async function getSale(saleId: string): Promise<Sale> {
  const { data } = await api.get<Sale>(`/sales/${encodeURIComponent(saleId)}`);
  return data;
}

export async function getSales(): Promise<Sale[]> {
  const { data } = await api.get<Sale[]>("/sales");
  return data;
}

/** Le client renonce après un acompte : l'acompte est conservé, la voiture redevient disponible. */
export async function cancelSale(saleId: string, reason: string): Promise<Sale> {
  const { data } = await api.put<Sale>(`/sales/${encodeURIComponent(saleId)}/annuler`, { reason });
  return data;
}
