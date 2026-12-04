import type { PaymentCategory } from "../types/Sale";
import { api } from "./apiClient";

export interface ReservationDepositRequest {
  saleId: string;
  reservationId: string;
  montant: number;
  referencePayment: string;
  paymentCategoryId: string;
}

export async function getPaymentCategories(): Promise<PaymentCategory[]> {
  const { data } = await api.get<PaymentCategory[]>("/payment-categories");
  return data;
}

export async function recordReservationDeposit(
  request: ReservationDepositRequest,
): Promise<void> {
  await api.post("/payments", request);
}
