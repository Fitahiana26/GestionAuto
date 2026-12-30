package mg.rkmadagascar.gestionautomobile.repository;

import mg.rkmadagascar.gestionautomobile.entity.Car;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.math.BigDecimal;

@Repository
public interface CarRepository extends JpaRepository<Car, String>, JpaSpecificationExecutor<Car> {

    /** Lit la voiture en la verrouillant : deux clients ne peuvent pas verser un acompte en même temps. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Car c WHERE c.id = :id")
    Optional<Car> findByIdForUpdate(@Param("id") String id);

    List<Car> findByCategoryId(String categoryId);
    List<Car> findByFuelTypeId(String fuelTypeId);
    List<Car> findByBrandId(String brandId);
    List<Car> findByStatusId(String statusId);
    long countByStatus_LibelleIgnoreCase(String libelle);
    long countByStatus_LibelleContainingIgnoreCase(String libelle);
    long countByDateAddedBetween(LocalDate startDate, LocalDate endDate);
    long countByStatus_LibelleIgnoreCaseAndDateAddedBetween(
            String libelle, LocalDate startDate, LocalDate endDate);
    long countByStatus_LibelleContainingIgnoreCaseAndDateAddedBetween(
            String libelle, LocalDate startDate, LocalDate endDate);
    List<Car> findAllByOrderByDateAddedDesc();
    List<Car> findAllByOrderByMileageAsc();

    @Query(value = """
    SELECT c.*
    FROM car c
    LEFT JOIN sale s ON s.id_car = c.id AND s.cancelled_at IS NULL
    GROUP BY c.id
    ORDER BY COUNT(s.id) DESC, c.date_added DESC, c.id ASC
    """, nativeQuery = true)
    List<Car> findAllBestSellingFirst();

    @Query(value = """
    SELECT c.*
    FROM car c
    INNER JOIN sale s ON s.id_car = c.id AND s.cancelled_at IS NULL
    WHERE c.id_status IN ('ST001', 'ST004', 'ST008', 'ST009')
    GROUP BY c.id
    ORDER BY COUNT(s.id) DESC, c.id ASC
    LIMIT 5
    """, nativeQuery = true)
List<Car> findTop5BestSellingCars();


    @Query("""
    SELECT c FROM Car c
    WHERE
        (:keyword = '' OR
            LOWER(c.nameCar) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
            LOWER(c.model) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
            LOWER(c.description) LIKE LOWER(CONCAT('%', :keyword, '%')))
    AND (:model = '' OR
            LOWER(c.model) LIKE LOWER(CONCAT('%', :model, '%')))
    AND (:brandId = '' OR c.brand.id = :brandId)
    AND (:categoryId = '' OR c.category.id = :categoryId)
    AND (:fuelTypeId = '' OR c.fuelType.id = :fuelTypeId)
    AND (:statusId = '' OR c.status.id = :statusId)
    AND (:color = '' OR
            LOWER(c.color) LIKE LOWER(CONCAT('%', :color, '%')))
    AND (:minYear IS NULL OR c.years >= :minYear)
    AND (:maxYear IS NULL OR c.years <= :maxYear)
    AND (:minPrice IS NULL OR c.price >= :minPrice)
    AND (:maxPrice IS NULL OR c.price <= :maxPrice)
    AND (:minMileage IS NULL OR c.mileage >= :minMileage)
    AND (:maxMileage IS NULL OR c.mileage <= :maxMileage)
    AND (
    :keyword = '' OR
    LOWER(c.nameCar) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
    LOWER(c.model) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
    LOWER(c.description) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
    LOWER(c.brand.libelle) LIKE LOWER(CONCAT('%', :keyword, '%'))
)
    """)
List<Car> searchCars(
        @Param("keyword") String keyword,
        @Param("model") String model,
        @Param("brandId") String brandId,
        @Param("categoryId") String categoryId,
        @Param("fuelTypeId") String fuelTypeId,
        @Param("statusId") String statusId,
        @Param("color") String color,
        @Param("minYear") Integer minYear,
        @Param("maxYear") Integer maxYear,
        @Param("minPrice") BigDecimal minPrice,
        @Param("maxPrice") BigDecimal maxPrice,
        @Param("minMileage") BigDecimal minMileage,
        @Param("maxMileage") BigDecimal maxMileage
);

 
}
