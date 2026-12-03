package mg.rkmadagascar.gestionautomobile.repository;

import mg.rkmadagascar.gestionautomobile.entity.Document;
import mg.rkmadagascar.gestionautomobile.dto.DocumentSummary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface DocumentRepository extends JpaRepository<Document, String> {

    List<Document> findBySaleIdOrderByDateDocDesc(String saleId);

    @Query("""
        SELECT new mg.rkmadagascar.gestionautomobile.dto.DocumentSummary(
            d.id, d.name, d.contentType, d.dateDoc, d.sale.id)
        FROM Document d
        ORDER BY d.dateDoc DESC
    """)
    List<DocumentSummary> findAllSummaries();

    @Query("""
        SELECT new mg.rkmadagascar.gestionautomobile.dto.DocumentSummary(
            d.id, d.name, d.contentType, d.dateDoc, d.sale.id)
        FROM Document d
        WHERE d.sale.id = :saleId
        ORDER BY d.dateDoc DESC
    """)
    List<DocumentSummary> findSummariesBySaleId(@Param("saleId") String saleId);
  // Récupérer tous les documents d'une vente
    List<Document> findAllBySaleId(String saleId);

    List<Document> findByNameStartingWithAndContentTypeOrderByDateDocDesc(
            String namePrefix, String contentType);

    Optional<Document> findBySaleIdAndNameAndContentType(
            String saleId, String name, String contentType);
}
