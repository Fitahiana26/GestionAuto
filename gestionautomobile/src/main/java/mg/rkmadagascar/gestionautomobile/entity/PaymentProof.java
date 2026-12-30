package mg.rkmadagascar.gestionautomobile.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

/**
 * Justificatif d'un paiement, enregistré en base64 dans la table payment. Entité séparée de Payment :
 * les listes de paiements ne chargent ainsi jamais les fichiers, qui peuvent peser plusieurs Mo.
 */
@Entity
@Table(name = "payment")
@Getter
public class PaymentProof {

    @Id
    @Column(name = "id", length = 50)
    private String id;

    /** Contenu du fichier en base64, sans préfixe "data:". */
    @Column(name = "justificatif", columnDefinition = "TEXT")
    private String content;

    @Column(name = "justificatif_type", length = 100)
    private String contentType;
}
