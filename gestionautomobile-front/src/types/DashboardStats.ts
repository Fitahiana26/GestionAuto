export interface DashboardStats {
  mois: number | null;
  annee: number | null;
  totalVoitures: number;
  voituresDisponibles: number;
  voituresEnTransit: number;
  chiffreAffaires: number;
  depensesTotales: number;
  /** null si l'utilisateur n'est pas SUPER_ADMIN : il révélerait le prix d'achat. */
  benefice: number | null;
  totalVentes: number;
}

export interface DashboardSeriesPoint {
  periode: string;
  nombreVentes: number;
  chiffreAffaires: number;
  depenses: number;
}