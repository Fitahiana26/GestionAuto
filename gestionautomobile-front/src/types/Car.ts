export interface CarReference {
  id: string;
  libelle: string | null;
}

export interface Car {
  id: string;
  nameCar: string | null;
  model: string | null;
  description: string | null;
  dateAdded: string | null;
  years: number | null;
  puissance: string | null;
  mileage: number | null;
  color: string | null;
  consumption: string | null;
  price: number | null;
  brand: CarReference | null;
  category: CarReference | null;
  fuelType: CarReference | null;
  status: CarReference | null;
}

export interface CarMedia {
  id: string;
  url: string | null;
}

export interface CarFormData {
  nameCar: string;
  model: string;
  description: string;
  years: number | null;
  puissance: string;
  mileage: number | null;
  color: string;
  consumption: string;
  price: number;
  purchasePrice: number | null;
  chassisNumber: string;
  registrationNumber: string;
  dateAdded: string;
  brandId: string;
  categoryId: string;
  fuelTypeId: string;
  statusId: string;
}
