package mg.rkmadagascar.gestionautomobile.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;

@Entity
@Table(name = "document")
@Getter
@Setter
@Schema(description = "Document (contrat, facture...) rattaché à une vente")
public class Document {

    @Id
    @Column(name = "id", length = 50)
    @Schema(description = "Identifiant unique, généré par le serveur")
    private String id;

    @Column(name = "document", columnDefinition = "TEXT")
    @Schema(description = "Contenu du document encodé en Base64")
    private String document;

    @Column(name = "file_name", length = 255)
    @Schema(description = "Nom du fichier", example = "contrat-vente.pdf")
    private String name;

    @Column(name = "content_type", length = 100)
    @Schema(description = "Type MIME du fichier", example = "application/pdf")
    private String contentType;

    @Column(name = "date_doc")
    @Schema(description = "Date du document", example = "2025-03-10")
    private LocalDate dateDoc;

    @ManyToOne
    @JoinColumn(name = "id_sale", nullable = false)
    @Schema(description = "Vente à laquelle le document est rattaché")
    private Sale sale;

    @PrePersist
    void generateId() {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }
    }
}
