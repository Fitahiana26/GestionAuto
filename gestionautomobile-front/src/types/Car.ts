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
