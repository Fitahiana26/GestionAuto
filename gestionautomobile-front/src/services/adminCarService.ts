import type { AuthUser } from "../types/Auth";
import type { Car, CarFormData, CarReference } from "../types/Car";
import { api } from "./apiClient";

export async function getAdminCars(): Promise<Car[]> {
  const { data } = await api.get<Car[]>("/admin/cars");
  return data;
}

export async function getAdminClients(): Promise<AuthUser[]> {
  const { data } = await api.get<AuthUser[]>("/users");
  return data.filter((user) => user.role?.libelle?.trim().toUpperCase() === "CLIENT");
}

/** Client venu directement à l'agence : seul le nom est obligatoire, avec un téléphone ou un CIN. */
export interface DirectClientData {
  name: string;
  firstName?: string;
  contact?: string;
  cin?: string;
  address?: string;
  email?: string;
}

export async function createDirectClient(client: DirectClientData): Promise<AuthUser> {
  const { data } = await api.post<AuthUser>("/users/clients", client);
  return data;
}

export async function createSaleForClient(
  carId: string,
  clientId: string,
  dueDate: string,
): Promise<void> {
  await api.post("/sales", null, { params: { carId, clientId, dueDate } });
}

export interface AdminReservationCreated {
  id: string;
  carId: string;
  statusId: string;
  statusLabel: string;
  reservationDate: string;
}

export async function createReservationForClient(
  carId: string,
  clientId: string,
): Promise<AdminReservationCreated> {
  const { data } = await api.post<AdminReservationCreated>("/reservations/admin", { carId, clientId });
  return data;
}

export async function getCarReferences(path: "brands" | "categories" | "fuel-types" | "statuses"): Promise<CarReference[]> {
  const { data } = await api.get<CarReference[]>(`/${path}`);
  return data;
}

export async function createCar(form: CarFormData): Promise<Car> {
  const { brandId, categoryId, fuelTypeId, statusId, ...fields } = form;
  const { data } = await api.post<Car>("/cars", {
    ...fields,
    brand: { id: brandId },
    category: { id: categoryId },
    fuelType: { id: fuelTypeId },
    status: { id: statusId },
  });
  return data;
}

export async function updateCarPower(carId: string, puissance: string): Promise<Car> {
  const { data } = await api.patch<Car>(`/cars/${encodeURIComponent(carId)}/puissance`, {
    puissance: puissance.trim() || null,
  });
  return data;
}
