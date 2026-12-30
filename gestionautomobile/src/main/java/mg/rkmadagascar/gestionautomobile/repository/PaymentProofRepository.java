package mg.rkmadagascar.gestionautomobile.repository;

import mg.rkmadagascar.gestionautomobile.entity.PaymentProof;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentProofRepository extends JpaRepository<PaymentProof, String> {

    /** Le paiement (même ligne de la table) doit déjà être enregistré. */
    @Modifying
    @Query("UPDATE PaymentProof p SET p.content = :content, p.contentType = :contentType WHERE p.id = :id")
    int store(@Param("id") String id, @Param("content") String content, @Param("contentType") String contentType);
}
