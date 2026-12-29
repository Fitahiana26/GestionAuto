export interface AuthUser {
  id: string;
  name: string;
  firstName?: string;
  email: string;
  contact?: string;
  cin?: string;
  address?: string;
  role?: { id: string; libelle: string };
  /** Permissions effectives, ex. VENTES_CREER. Vide pour un client. */
  permissions?: string[];
}

export interface LoginData {
  email: string;
  password: string;
}

export interface RegisterData extends LoginData {
  name: string;
  firstName?: string;
  contact?: string;
  address?: string;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: "Bearer";
  expiresIn: number;
  user: AuthUser;
}