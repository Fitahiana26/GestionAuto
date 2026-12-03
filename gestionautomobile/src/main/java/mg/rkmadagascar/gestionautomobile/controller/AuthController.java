package mg.rkmadagascar.gestionautomobile.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import mg.rkmadagascar.gestionautomobile.dto.AuthResponse;
import mg.rkmadagascar.gestionautomobile.dto.LoginRequest;
import mg.rkmadagascar.gestionautomobile.dto.RegisterRequest;
import mg.rkmadagascar.gestionautomobile.entity.User;
import mg.rkmadagascar.gestionautomobile.service.AuthService;
import mg.rkmadagascar.gestionautomobile.service.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;

@Tag(name = "Authentification", description = "Inscription, connexion (JWT) et profil de l'utilisateur connecté")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService service;
    private final JwtService jwtService;

    @Operation(summary = "Inscrire un client",
            description = "Crée un compte avec le rôle CLIENT et retourne directement un token JWT. Nom, email et mot de passe sont obligatoires.")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Compte créé, token JWT retourné"),
            @ApiResponse(responseCode = "400", description = "Nom, email ou mot de passe manquant", content = @Content),
            @ApiResponse(responseCode = "409", description = "Email déjà utilisé", content = @Content)
    })
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@RequestBody RegisterRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(createResponse(service.register(req)));
    }

    @Operation(summary = "Se connecter",
            description = "Authentifie l'utilisateur par email et mot de passe et retourne un token JWT à envoyer dans l'en-tête Authorization: Bearer <token>.")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Authentification réussie, token JWT retourné"),
            @ApiResponse(responseCode = "400", description = "Email ou mot de passe manquant", content = @Content),
            @ApiResponse(responseCode = "401", description = "Email ou mot de passe incorrect", content = @Content)
    })
    @PostMapping("/login")
    public AuthResponse login(@RequestBody LoginRequest req) {
        return createResponse(service.login(req));
    }

    private AuthResponse createResponse(User user) {
        return jwtService.createAuthResponse(user);
    }


    @Operation(summary = "Profil de l'utilisateur connecté",
            description = "Retourne les informations de l'utilisateur identifié par le token JWT, avec son rôle.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Profil retourné"),
            @ApiResponse(responseCode = "401", description = "Token absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "404", description = "Utilisateur introuvable", content = @Content)
    })
    @GetMapping("/me")
public AuthResponse.AuthUser getCurrentUser(
        @AuthenticationPrincipal UserDetails userDetails) {

    User user = service.getCurrentUser(userDetails.getUsername());

    return new AuthResponse.AuthUser(
            user.getId(),
            user.getName(),
            user.getFirstName(),
            user.getEmail(),
            user.getContact(),
            user.getAddress(),
            new AuthResponse.RoleInfo(
                    user.getRole().getId(),
                    user.getRole().getLibelle()
            )
    );

}
}