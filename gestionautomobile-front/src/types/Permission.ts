export type PermissionAction = "CONSULTER" | "CREER" | "MODIFIER" | "SUPPRIMER";

/** Codes des modules, identiques à AppModule côté backend. */
export type ModuleCode =
  | "TABLEAU_DE_BORD"
  | "STATISTIQUES"
  | "VEHICULES"
  | "RESERVATIONS"
  | "VENTES"
  | "PAIEMENTS"
  | "DEPENSES"
  | "UTILISATEURS"
  | "MESSAGES"
  | "DOCUMENTS"
  | "CONTENU_SITE"
  | "PARAMETRES";

export type Permission = `${ModuleCode}_${PermissionAction}`;

export interface PermissionCatalog {
  modules: { code: string; libelle: string; actions: PermissionAction[] }[];
  /** Permission → permissions ajoutées automatiquement avec elle. */
  required: Record<string, string[]>;
  commercialRequired: string[];
}

export type StaffRole = "ADMIN" | "COMMERCIAL" | "COMPTABLE";

export interface AdminUser {
  id: string;
  name: string | null;
  firstName: string | null;
  email: string | null;
  contact: string | null;
  cin: string | null;
  address: string | null;
  actif: boolean;
  role: string;
  permissions: string[];
}

export interface AdminUserPayload {
  name: string;
  firstName: string;
  email?: string;
  password?: string;
  contact: string;
  cin: string;
  address: string;
  role?: string;
  permissions?: string[];
}

export interface Activity {
  id: string;
  dateAction: string;
  userId: string | null;
  userEmail: string | null;
  userRole: string | null;
  module: string | null;
  action: string;
  detail: string | null;
  statut: number;
}

export interface ActivityPage {
  items: Activity[];
  page: number;
  totalPages: number;
  total: number;
}
