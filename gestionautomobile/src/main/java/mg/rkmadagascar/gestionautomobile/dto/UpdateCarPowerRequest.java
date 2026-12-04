package mg.rkmadagascar.gestionautomobile.dto;

import jakarta.validation.constraints.Size;

public record UpdateCarPowerRequest(@Size(max = 50) String puissance) {
}
