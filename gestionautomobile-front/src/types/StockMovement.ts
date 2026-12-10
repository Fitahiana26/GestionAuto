import type { Car } from "./Car";

export interface MovementType {
  id: string;
  movementType: string;
}

export interface StockMovement {
  id: string;
  quantity: number | null;
  movementDate: string | null;
  observation: string | null;
  car: Car;
  movementType: MovementType;
}
