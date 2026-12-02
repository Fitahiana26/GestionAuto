package mg.rkmadagascar.gestionautomobile.repository;

import mg.rkmadagascar.gestionautomobile.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface DocumentRepository extends JpaRepository<Document, String> {

    List<Document> findBySaleIdOrderByDateDocDesc(String saleId);
  // Récupérer tous les documents d'une vente
    List<Document> findAllBySaleId(String saleId);
}
