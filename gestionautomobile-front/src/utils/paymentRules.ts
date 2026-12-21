export interface PaymentRule {
    referenceRequired: boolean;
    imageRequired: boolean;
    referenceLabel: string;
    imageLabel: string;
}

const RULES: Record<string, PaymentRule> = {
    PCAT001: { referenceRequired: false, imageRequired: true, referenceLabel: "Référence", imageLabel: "Facture ou reçu" },
    PCAT002: { referenceRequired: true, imageRequired: false, referenceLabel: "Référence Mvola", imageLabel: "Capture d’écran" },
    PCAT003: { referenceRequired: true, imageRequired: true, referenceLabel: "Référence du virement", imageLabel: "Bordereau bancaire" },
    PCAT004: { referenceRequired: true, imageRequired: true, referenceLabel: "N° du chèque", imageLabel: "Photo du chèque" },
    PCAT005: { referenceRequired: false, imageRequired: true, referenceLabel: "Image de la récue", imageLabel: "Photo de la récue" },
};

const DEFAULT_RULE: PaymentRule = {
    referenceRequired: false,
    imageRequired: false,
    referenceLabel: "Référence",
    imageLabel: "Justificatif",
};

export const getPaymentRule = (categoryId: string): PaymentRule => RULES[categoryId] ?? DEFAULT_RULE;

// Adresse du backend, sans "/api" (les fichiers sont servis sur /uploads/...)
const API_ORIGIN: string = import.meta.env.VITE_API_URL ?? "http://localhost:8080";

export const getJustificatifUrl = (path: string): string =>
    path.startsWith("http") ? path : `${API_ORIGIN}${path}`;