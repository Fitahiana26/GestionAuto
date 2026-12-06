package mg.rkmadagascar.gestionautomobile.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Informations nécessaires pour ajouter une vidéo Facebook")
public record VideoMediaRequest(
        @NotBlank
        @Size(max = 6000)
        @Schema(description = "URL HTTPS publique d'une vidéo Facebook", example = "https://www.facebook.com/reel/123456789")
        String url,
        @NotBlank
        @Size(max = 2000)
        @Schema(description = "Description de la vidéo", example = "Présentation du véhicule")
        String description) {
}
