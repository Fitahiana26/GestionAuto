export interface Entreprise {
  id: string;
  name: string;
  nif: string | null;
  stat: string | null;
  logo: string | null;
  address: string | null;
}

export type EntrepriseInput = Omit<Entreprise, "id">;
