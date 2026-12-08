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
  /** Calculé par le serveur : la date d'expiration est dépassée. */
  expired?: boolean;
  car: Car;
  status: ReservationStatus;
  user: ReservationUser;
}
