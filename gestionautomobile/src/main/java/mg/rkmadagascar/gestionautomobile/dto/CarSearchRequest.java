
package mg.rkmadagascar.gestionautomobile.dto;

import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CarSearchRequest {

    private String keyword;

    private String brandId;
    private String categoryId;
    private String fuelTypeId;
    private String statusId;

    private String color;

    private Integer minYear;
    private Integer maxYear;

    private BigDecimal minPrice;
    private BigDecimal maxPrice;

    private BigDecimal minMileage;
    private BigDecimal maxMileage;
}
