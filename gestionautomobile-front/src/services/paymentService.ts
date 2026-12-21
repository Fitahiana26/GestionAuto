import type { PaymentCategory, SalePayment } from "../types/Sale";
import { api } from "./apiClient";

export interface ReservationDepositRequest {
  saleId: string;
  reservationId?: string;
  montant: number;
  referencePayment: string;
  paymentCategoryId: string;
}

/** Acompte d'une réservation : le serveur crée la vente et le paiement ensemble, ou rien du tout. */
export interface ReservationDepositWithSaleRequest {
  reservationId: string;
  sellingPrice: number;
  dueDate: string;
  montant: number;
  referencePayment: string;
  paymentCategoryId: string;
}

/**
 * Le back attend du multipart : une partie "data" (JSON) et une partie "justificatif" (image).
 * La partie "data" doit porter le type application/json, sinon Spring répond 415.
 */
function toFormData(data: object, justificatif: File | null): FormData {
  const form = new FormData();
  form.append("data", new Blob([JSON.stringify(data)], { type: "application/json" }));
  if (justificatif) {
    form.append("justificatif", justificatif);
  }
  return form;
}

export async function getPaymentCategories(): Promise<PaymentCategory[]> {
  const { data } = await api.get<PaymentCategory[]>("/payment-categories");
  return data;
}

export async function getSalePayments(): Promise<SalePayment[]> {
  const { data } = await api.get<SalePayment[]>("/payments/lister");
  return data;
}

export async function recordReservationDeposit(
  request: ReservationDepositRequest,
  justificatif: File | null,
): Promise<void> {
  await api.post("/payments", toFormData(request, justificatif));
}

export async function recordDepositWithSale(
  request: ReservationDepositWithSaleRequest,
  justificatif: File | null,
): Promise<void> {
  await api.post("/payments/acompte", toFormData(request, justificatif));
}