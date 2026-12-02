
package mg.rkmadagascar.gestionautomobile.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ExpenseRequest(
    BigDecimal amount,
    LocalDate expenceDate,
    String description,
    String noticed,
    String idCar,
    String idExpenseCategory
) {}
