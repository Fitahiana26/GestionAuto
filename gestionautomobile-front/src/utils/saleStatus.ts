import type { Sale } from "../types/Sale";

export type SaleStatus = "PAYEE" | "ACOMPTE" | "NON_PAYEE" | "ANNULEE";

export const SALE_STATUS_LABELS: Record<SaleStatus, string> = {
  PAYEE: "Payée",
  ACOMPTE: "Acompte partiel",
  NON_PAYEE: "Aucun paiement",
  ANNULEE: "Annulée, acompte conservé",
};

/**
 * Reste à payer, même règle que le serveur : le reste enregistré fait foi ; s'il manque
 * (anciennes ventes ou vente sans paiement), il est déduit des paiements reçus.
 */
export function saleRemaining(sale: Sale, totalPaid = 0): number {
  return sale.remainingAmount ?? Math.max(0, sale.sellingPrice - totalPaid);
}

export function saleStatus(sale: Sale, totalPaid = 0): SaleStatus {
  if (sale.cancelledAt) return "ANNULEE";
  const remaining = saleRemaining(sale, totalPaid);
  if (remaining <= 0) return "PAYEE";
  return totalPaid > 0 || remaining < sale.sellingPrice ? "ACOMPTE" : "NON_PAYEE";
}
