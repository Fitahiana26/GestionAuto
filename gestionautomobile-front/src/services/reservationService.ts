import type { Reservation } from "../types/Reservation";
import { api } from "./apiClient";

export async function getPendingReservations(): Promise<Reservation[]> {
  const { data } = await api.get<Reservation[]>("/reservations/non-confirmees");
  return data;
}

export async function expireReservation(id: string): Promise<Reservation> {
  const { data } = await api.put<Reservation>(`/reservations/${encodeURIComponent(id)}/expirer`);
  return data;
}

export async function cancelReservation(id: string): Promise<Reservation> {
  const { data } = await api.put<Reservation>(`/reservations/${encodeURIComponent(id)}/annuler`);
  return data;
}

/** Réservations confirmées sans aucun paiement enregistré : à vérifier. */
export async function getConfirmedReservationsWithoutPayment(): Promise<Reservation[]> {
  const { data } = await api.get<Reservation[]>("/reservations/confirmees/sans-paiement");
  return data;
}

/** Acomptes en cours : vente partiellement payée. */
export async function getReservationsWithDeposit(): Promise<Reservation[]> {
  const { data } = await api.get<Reservation[]>("/reservations/confirmees");
  return data;
}
