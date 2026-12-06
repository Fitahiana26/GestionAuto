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

    List<Sale> findByCarId(String carId);
    Optional<Sale> findFirstByCarIdAndUserId(String carId, String userId);

    /** Lit la vente en la verrouillant jusqu'à la fin de la transaction (SELECT ... FOR UPDATE). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Sale s WHERE s.id = :id")
    Optional<Sale> findByIdForUpdate(@Param("id") String id);
    boolean existsByCarId(String carId);

    @Query("SELECT COALESCE(SUM(s.sellingPrice), 0) FROM Sale s")
    BigDecimal sumSellingPrices();

    @Query("""
        SELECT COALESCE(SUM(s.sellingPrice), 0) FROM Sale s
        WHERE s.dateOfSale BETWEEN :startDate AND :endDate
    """)
    BigDecimal sumSellingPricesBetween(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    @Query("SELECT COALESCE(SUM(s.car.purchasePrice), 0) FROM Sale s")
    BigDecimal sumPurchasePricesForSoldCars();

    @Query("""
        SELECT COALESCE(SUM(s.car.purchasePrice), 0) FROM Sale s
        WHERE s.dateOfSale BETWEEN :startDate AND :endDate
    """)
    BigDecimal sumPurchasePricesForSoldCarsBetween(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    long countByDateOfSaleBetween(LocalDate startDate, LocalDate endDate);

    @Query("""
        SELECT s FROM Sale s
        WHERE s.dueDate < :today
        AND (s.remainingAmount IS NULL OR s.remainingAmount > 0)
        ORDER BY s.dueDate ASC
    """)
    List<Sale> findPaiementsEnRetard(@Param("today") LocalDate today);
}
