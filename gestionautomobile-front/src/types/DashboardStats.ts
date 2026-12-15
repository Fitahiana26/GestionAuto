export interface DashboardStats {
  mois: number | null;
  annee: number | null;
  totalVoitures: number;
  voituresDisponibles: number;
  voituresEnTransit: number;
  chiffreAffaires: number;
  depensesTotales: number;
  benefice: number;
  totalVentes: number;
}

export interface DashboardSeriesPoint {
  periode: string;
  nombreVentes: number;
  chiffreAffaires: number;
  depenses: number;
}