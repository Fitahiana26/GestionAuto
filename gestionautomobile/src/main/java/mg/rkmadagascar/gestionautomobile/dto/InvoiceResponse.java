package mg.rkmadagascar.gestionautomobile.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import mg.rkmadagascar.gestionautomobile.entity.Document;

@Schema(description = "Métadonnées d'une facture")
public record InvoiceResponse(
        @Schema(description = "Identifiant de la facture") String id,
        @Schema(description = "Identifiant de la vente facturée") String saleId,
        @Schema(description = "Nom du fichier", example = "facture-2025-001.pdf") String name,
        @Schema(description = "Type MIME du fichier", example = "application/pdf") String contentType,
        @Schema(description = "Date de la facture", example = "2025-03-10") LocalDate dateDoc) {

    public static InvoiceResponse from(Document document) {
        return new InvoiceResponse(
                document.getId(),
                document.getSale().getId(),
                document.getName(),
                document.getContentType(),
                document.getDateDoc());
    }
}
