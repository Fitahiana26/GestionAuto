package mg.rkmadagascar.gestionautomobile.dto;

/** Fichier justificatif d'un paiement. */
public record Justificatif(String fileName, String contentType, byte[] content) {
}
