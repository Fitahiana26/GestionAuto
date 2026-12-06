package mg.rkmadagascar.gestionautomobile.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

/** Document sans son contenu : pour les listes (le contenu peut peser 15 Mo par document). */
@Schema(description = "Document sans son contenu (pour les listes)")
public record DocumentSummary(
        @Schema(description = "Identifiant du document") String id,
        @Schema(description = "Nom du fichier", example = "contrat-vente.pdf") String name,
        @Schema(description = "Type MIME", example = "application/pdf") String contentType,
        @Schema(description = "Date du document", example = "2025-03-10") LocalDate dateDoc,
        @Schema(description = "Identifiant de la vente") String saleId) {
}
