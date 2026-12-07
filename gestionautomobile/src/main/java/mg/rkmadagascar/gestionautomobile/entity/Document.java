package mg.rkmadagascar.gestionautomobile.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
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

    // Contenu Base64 (jusqu'à 15 Mo) : accepté en entrée mais jamais renvoyé dans le JSON,
    // pour que les listes restent légères. Téléchargement : GET /api/documents/{id}/download
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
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

    // Client de la vente : renseigné par le serveur, jamais lu depuis la requête.
    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_user")
    private User user;



    @PrePersist
    void generateId() {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }
    }
}
