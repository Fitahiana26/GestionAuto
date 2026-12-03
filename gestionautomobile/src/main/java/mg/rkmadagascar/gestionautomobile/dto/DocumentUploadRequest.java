package mg.rkmadagascar.gestionautomobile.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "Document à importer, contenu encodé en Base64")
public class DocumentUploadRequest {

    @NotBlank
    @Size(max = 255)
    @Schema(description = "Nom du fichier (obligatoire, 255 caractères maximum)", example = "contrat-vente.pdf")
    private String name;

    @Size(max = 100)
    @Schema(description = "Type MIME du fichier (100 caractères maximum)", example = "application/pdf")
    private String contentType;

    @NotBlank
    @Size(max = 20_971_520)
    @Schema(description = "Contenu du fichier encodé en Base64 (obligatoire, 20 Mo maximum)")
    private String contentBase64;
}
