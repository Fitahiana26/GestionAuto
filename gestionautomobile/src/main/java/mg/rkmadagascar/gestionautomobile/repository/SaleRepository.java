package mg.rkmadagascar.gestionautomobile.repository;

import mg.rkmadagascar.gestionautomobile.entity.Sale;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface SaleRepository extends JpaRepository<Sale, String> {

    @Query(value = "SELECT nextval('sale_id_seq')", nativeQuery = true)
    long nextIdNumber();

    List<Sale> findByCarIdAndCancelledAtIsNull(String carId);
    Optional<Sale> findFirstByCarIdAndUserIdAndCancelledAtIsNull(String carId, String userId);

    /** Lit la vente en la verrouillant jusqu'à la fin de la transaction (SELECT ... FOR UPDATE). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Sale s WHERE s.id = :id")
    Optional<Sale> findByIdForUpdate(@Param("id") String id);
    boolean existsByCarId(String carId);

    /*
     * Une vente annulée (client qui renonce) ne compte que pour l'acompte conservé,
     * et sa voiture n'est pas comptée comme vendue.
     */
    String REVENUE = "SELECT COALESCE(SUM(CASE WHEN s.cancelledAt IS NULL THEN s.sellingPrice"
            + " ELSE s.sellingPrice - COALESCE(s.remainingAmount, 0) END), 0) FROM Sale s";

    @Query(REVENUE)
    BigDecimal sumSellingPrices();

    @Query(REVENUE + " WHERE s.dateOfSale BETWEEN :startDate AND :endDate")
    BigDecimal sumSellingPricesBetween(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    @Query("SELECT COALESCE(SUM(s.car.purchasePrice), 0) FROM Sale s WHERE s.cancelledAt IS NULL")
    BigDecimal sumPurchasePricesForSoldCars();

    @Query("""
        SELECT COALESCE(SUM(s.car.purchasePrice), 0) FROM Sale s
        WHERE s.cancelledAt IS NULL AND s.dateOfSale BETWEEN :startDate AND :endDate
    """)
    BigDecimal sumPurchasePricesForSoldCarsBetween(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    long countByCancelledAtIsNull();

    long countByDateOfSaleBetweenAndCancelledAtIsNull(LocalDate startDate, LocalDate endDate);

    @Query("""
        SELECT s FROM Sale s
        WHERE s.cancelledAt IS NULL AND s.dueDate < :today
        AND (s.remainingAmount > 0 OR (s.remainingAmount IS NULL AND s.sellingPrice >
            (SELECT COALESCE(SUM(p.montant), 0) FROM Payment p WHERE p.sale.id = s.id)))
        ORDER BY s.dueDate ASC
    """)
    List<Sale> findPaiementsEnRetard(@Param("today") LocalDate today);
}
