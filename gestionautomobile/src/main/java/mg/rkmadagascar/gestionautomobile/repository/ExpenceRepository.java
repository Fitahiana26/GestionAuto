package mg.rkmadagascar.gestionautomobile.repository;

import mg.rkmadagascar.gestionautomobile.entity.Expence;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface ExpenceRepository extends JpaRepository<Expence, String> {

    List<Expence> findByCarId(String carId);

    List<Expence> findByExpenseCategoryId(String expenseCategoryId);

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM Expence e")
    BigDecimal sumAmounts();

    @Query("""
                SELECT COALESCE(SUM(e.amount), 0) FROM Expence e
                WHERE e.expenceDate BETWEEN :startDate AND :endDate
            """)
    BigDecimal sumAmountsBetween(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    @Query("""
                SELECT e FROM Expence e
                WHERE (:id IS NULL OR e.id = :id)
                AND (:amount IS NULL OR e.amount = :amount)
                AND (:dateStart IS NULL OR e.expenceDate >= :dateStart)
                AND (:dateEnd IS NULL OR e.expenceDate <= :dateEnd)
                AND (:description IS NULL OR LOWER(e.description) LIKE LOWER(CONCAT('%', :description, '%')))
                AND (:idCar IS NULL OR e.car.id = :idCar)
                AND (:idExpenseCategory IS NULL OR e.expenseCategory.id = :idExpenseCategory)
                ORDER BY e.expenceDate DESC
            """)
    List<Expence> findByFilters(
            @Param("id") String id,
            @Param("amount") BigDecimal amount,
            @Param("dateStart") LocalDate dateStart,
            @Param("dateEnd") LocalDate dateEnd,
            @Param("description") String description,
            @Param("idCar") String idCar,
            @Param("idExpenseCategory") String idExpenseCategory);

    @Query(value = """
            SELECT
                c.id AS idCar,
                c.name_car AS nameCar,
                STRING_AGG(DISTINCT ec.name_category, ', ') AS categories,
                SUM(e.amount) AS totalExpense
            FROM expence e
            INNER JOIN car c ON c.id = e.id_car
            INNER JOIN expense_category ec ON ec.id = e.id_expense_category
            GROUP BY c.id, c.name_car
            ORDER BY SUM(e.amount) DESC
            """, nativeQuery = true)
    List<Object[]> getTotalExpenseByCar();
}