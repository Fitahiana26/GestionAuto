import type { Reservation } from "../types/Reservation";
import type { Sale } from "../types/Sale";
import { api } from "./apiClient";

export async function getReservation(reservationId: string): Promise<Reservation> {
  const { data } = await api.get<Reservation>(`/reservations/${encodeURIComponent(reservationId)}`);
  return data;
}

export async function createSaleForReservation(
  reservation: Reservation,
  dueDate: string,
  sellingPrice: number,
): Promise<Sale> {
  const { data } = await api.post<Sale>("/sales", null, {
    params: {
      carId: reservation.car.id,
      clientId: reservation.user.id,
      dueDate,
      sellingPrice,
    },
  });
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
