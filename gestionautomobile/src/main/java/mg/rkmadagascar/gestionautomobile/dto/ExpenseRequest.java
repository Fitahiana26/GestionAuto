
package mg.rkmadagascar.gestionautomobile.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "Données de création d'une dépense")
public record ExpenseRequest(
        @Schema(description = "Montant de la dépense", example = "150000") BigDecimal amount,
        @Schema(description = "Date de la dépense", example = "2025-03-10") LocalDate expenceDate,
        @Schema(description = "Description de la dépense", example = "Remplacement des plaquettes de frein") String description,
        @Schema(description = "Identifiant du véhicule concerné") String idCar,
        @Schema(description = "Identifiant de la catégorie de dépense") String idExpenseCategory,
        @Schema(description = "Image en base64 (sans préfixe data:), facultative") String imageBase64,
        @Schema(description = "Type MIME de l'image", example = "image/png") String imageType) {
}
