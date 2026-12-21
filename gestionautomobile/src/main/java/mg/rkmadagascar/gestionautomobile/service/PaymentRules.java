package mg.rkmadagascar.gestionautomobile.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

public final class PaymentRules {

    public record Rule(boolean referenceRequired, boolean imageRequired, String imageLabel) {
    }

    private static final Map<String, Rule> RULES = Map.of(
            "PCAT001", new Rule(false, true, "la facture ou le reçu"), // Espèces
            "PCAT002", new Rule(true, false, "la capture d'écran"), // Mobile Money
            "PCAT003", new Rule(true, true, "le bordereau bancaire"), // Virement bancaire
            "PCAT004", new Rule(true, true, "la photo du chèque"), // Chèque
            "PCAT005", new Rule(true, true, "Photo de la récue") // Règlement par carte bancaire
    );

    // Catégorie inconnue (ajoutée plus tard en base) : rien d'obligatoire
    private static final Rule DEFAULT = new Rule(false, false, "le justificatif");

    private PaymentRules() {
    }

    public static Rule of(String categoryId) {
        return RULES.getOrDefault(categoryId, DEFAULT);
    }

    public static void valider(String categoryId, String reference, boolean hasImage) {
        Rule rule = of(categoryId);
        if (rule.referenceRequired() && (reference == null || reference.isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La référence est obligatoire pour ce mode de paiement");
        }
        if (rule.imageRequired() && !hasImage) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Joignez " + rule.imageLabel() + " pour ce mode de paiement");
        }
    }
}