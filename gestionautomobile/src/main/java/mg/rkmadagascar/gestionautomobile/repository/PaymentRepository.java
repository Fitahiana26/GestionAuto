package mg.rkmadagascar.gestionautomobile.repository;

import mg.rkmadagascar.gestionautomobile.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import java.util.List;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, String> {

    @Query(value = "SELECT nextval('payment_id_seq')", nativeQuery = true)
    long nextIdNumber();

    List<Payment> findBySaleId(String saleId);
    boolean existsBySaleId(String saleId);
    List<Payment> findByPaymentStatusId(String paymentStatusId);
    List<Payment> findByPaymentCategoryId(String paymentCategoryId);
    List<Payment> findAllByOrderByDatePaymentDesc();
    List<Payment> findBySaleIdOrderByDatePaymentAsc(String saleId);

    @Query("SELECT COALESCE(SUM(p.montant), 0) FROM Payment p WHERE p.sale.id = :saleId")
    BigDecimal sumMontantBySaleId(@Param("saleId") String saleId);
}
