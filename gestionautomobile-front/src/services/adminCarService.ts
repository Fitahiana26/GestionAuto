import type { AuthUser } from "../types/Auth";
import type { Car } from "../types/Car";
import { api } from "./apiClient";

export async function getAdminCars(): Promise<Car[]> {
  const { data } = await api.get<Car[]>("/admin/cars");
  return data;
}

export async function getAdminClients(): Promise<AuthUser[]> {
  const { data } = await api.get<AuthUser[]>("/users");
  return data.filter((user) => user.role?.libelle?.trim().toUpperCase() === "CLIENT");
}

export async function createSaleForClient(
  carId: string,
  clientId: string,
  dueDate: string,
): Promise<void> {
  await api.post("/sales", null, { params: { carId, clientId, dueDate } });
}

export async function createReservationForClient(carId: string, clientId: string): Promise<void> {
  await api.post("/reservations/admin", { carId, clientId });
}
