package mg.rkmadagascar.gestionautomobile.dto;

import java.time.LocalDate;

/** Document sans son contenu : pour les listes (le contenu peut peser 15 Mo par document). */
public record DocumentSummary(
        String id,
        String name,
        String contentType,
        LocalDate dateDoc,
        String saleId) {
}
