import type { Car } from "./Car";

export interface ReservationStatus {
  id: string;
  libelle: string;
}

export interface ReservationUser {
  id: string;
  name?: string;
  firstName?: string;
  email: string;
  contact?: string;
}

export interface Reservation {
  id: string;
  reservationDate: string;
  expirationDate?: string | null;
  car: Car;
  status: ReservationStatus;
  user: ReservationUser;
}
