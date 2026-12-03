package mg.rkmadagascar.gestionautomobile.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(description = "Résultat d'un import de véhicules")
public record CarImportResult(
        @Schema(description = "Nombre de véhicules importés avec succès", example = "12") int imported,
        @Schema(description = "Erreurs rencontrées, ligne par ligne") List<RowError> errors) {

    @Schema(description = "Erreur sur une ligne du fichier importé")
    public record RowError(
            @Schema(description = "Numéro de la ligne dans le fichier", example = "4") int row,
            @Schema(description = "Motif du rejet", example = "Numéro de châssis déjà utilisé.") String message) {
    }
}
