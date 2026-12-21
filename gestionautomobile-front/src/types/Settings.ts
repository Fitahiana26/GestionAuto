
export interface Brand {
    id: string;
    libelle: string;
}

export interface Category {
    id: string;
    libelle: string;
}

export interface FuelType {
    id: string;
    libelle: string;
}

export interface PaymentCategory {
    id: string;
    paymentCategory: string;
}

export interface Role {
    id: string;
    libelle: string;
}

export interface Status {
    id: string;
    libelle: string;
}

export interface MovementType {
    id: string;
    movementType: string;
}

export interface ExpenseCategory {
    id: string;
    nameCategory: string;
    noticed: string | null;
}

export interface MouvementReservation {
    id: string;
    typeMvt: string;
}

export type SettingsEndpoint =
    | "brands"
    | "categories"
    | "fuel-types"
    | "payment-categories"
    | "roles"
    | "statuses"
    | "movement-types"
    | "expense-categories"
    | "mouvement-reservations";

export type SettingsRecord =
    | Brand
    | Category
    | FuelType
    | PaymentCategory
    | Role
    | Status
    | MovementType
    | ExpenseCategory
    | MouvementReservation;
