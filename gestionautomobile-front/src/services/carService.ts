import { api } from "./apiClient";
import type { Car, CarMedia } from "../types/Car";

export async function getVoitures(): Promise<Car[]> {
  const { data } = await api.get<Car[]>("/cars");
  return data;
}

export async function getVoiture(id: string): Promise<Car> {
  const { data } = await api.get<Car>(`/cars/${encodeURIComponent(id)}`);
  return data;
}

export async function getCarMedias(id: string): Promise<CarMedia[]> {
  const { data } = await api.get<CarMedia[]>(`/car-medias/car/${encodeURIComponent(id)}`);
  return data;
}
