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
    PCAT005: { referenceRequired: false, imageRequired: true, referenceLabel: "Référence du paiement par carte", imageLabel: "Photo du reçu" },
};

const DEFAULT_RULE: PaymentRule = {
    referenceRequired: false,
    imageRequired: false,
    referenceLabel: "Référence",
    imageLabel: "Justificatif",
};

export const getPaymentRule = (categoryId: string): PaymentRule => RULES[categoryId] ?? DEFAULT_RULE;

// Passe par l'API (même origine, cookie de session) : le serveur vérifie le droit de voir les paiements.
export const getJustificatifUrl = (paymentId: string): string =>
    `/api/payments/${encodeURIComponent(paymentId)}/justificatif`;