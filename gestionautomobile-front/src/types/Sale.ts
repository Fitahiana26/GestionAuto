import type { Car } from "./Car";
import type { ReservationUser } from "./Reservation";

export interface Sale {
  id: string;
  sellingPrice: number;
  remainingAmount: number | null;
  dueDate: string;
  dateOfSale: string;
  car: Car;
  user: ReservationUser | null;
  /** Renseigné quand le client a renoncé après un acompte. */
  cancelledAt?: string | null;
  cancelReason?: string | null;
  cancelledBy?: string | null;
}

export interface PaymentCategory {
  id: string;
  paymentCategory: string;
}

export interface SalePayment {
  paymentId: string;
  saleId: string;
  montant: number | null;
  datePayment: string | null;
  referencePayment: string | null;
  paymentStatus: string;
  paymentCategory: string;
  justificatifUrl?: string | null;
}
