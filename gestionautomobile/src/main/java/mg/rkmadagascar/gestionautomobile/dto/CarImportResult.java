package mg.rkmadagascar.gestionautomobile.dto;

import java.util.List;

public record CarImportResult(int imported, List<RowError> errors) {

    public record RowError(int row, String message) {
    }
}
