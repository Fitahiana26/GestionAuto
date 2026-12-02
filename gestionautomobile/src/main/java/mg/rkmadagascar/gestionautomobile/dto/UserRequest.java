package mg.rkmadagascar.gestionautomobile.dto;

/**
 * Création / modification d'un utilisateur par un administrateur.
 * En modification, un champ absent (null) garde sa valeur actuelle ;
 * le mot de passe n'est changé que s'il est fourni.
 */
public record UserRequest(
        String name,
        String firstName,
        String email,
        String password,
        String contact,
        String cin,
        String address,
        String roleId) {
}
