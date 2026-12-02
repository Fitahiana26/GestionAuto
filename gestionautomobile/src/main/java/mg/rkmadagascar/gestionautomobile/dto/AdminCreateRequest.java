package mg.rkmadagascar.gestionautomobile.dto;

public record AdminCreateRequest(
        String name,
        String firstName,
        String email,
        String password,
        String contact,
        String address
) {
}
