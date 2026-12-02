
package mg.rkmadagascar.gestionautomobile.dto;

import java.math.BigDecimal;

public record ExpenseCarTotal(
    String idCar,
    String nameCar,
    String categories,
    BigDecimal totalExpense
) {}
