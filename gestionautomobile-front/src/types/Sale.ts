import type { Car } from "./Car";
import type { ReservationUser } from "./Reservation";

export interface Sale {
  id: string;
  sellingPrice: number;
  remainingAmount: number | null;
  dueDate: string;
  dateOfSale: string;
  car: Car;
  user: ReservationUser;
}

export interface PaymentCategory {
  id: string;
  paymentCategory: string;
}

export interface SalePayment {
  id: string;
  montant: number | null;
  datePayment: string | null;
  referencePayment: string | null;
  paymentStatus: { id: string; libelle: string } | null;
  paymentCategory: PaymentCategory | null;
  sale: { id: string };
}
