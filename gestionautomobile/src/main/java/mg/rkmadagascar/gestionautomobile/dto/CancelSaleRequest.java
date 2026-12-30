package mg.rkmadagascar.gestionautomobile.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Renonciation du client après un acompte")
public record CancelSaleRequest(
        @NotBlank(message = "Le motif est obligatoire")
        @Size(max = 255, message = "Le motif ne doit pas dépasser 255 caractères")
        @Schema(description = "Motif de l'annulation", example = "Le client renonce à l'achat")
        String reason) {
}
