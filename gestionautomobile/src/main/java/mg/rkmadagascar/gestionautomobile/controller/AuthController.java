package mg.rkmadagascar.gestionautomobile.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import mg.rkmadagascar.gestionautomobile.dto.AuthResponse;
import mg.rkmadagascar.gestionautomobile.dto.LoginRequest;
import mg.rkmadagascar.gestionautomobile.dto.RegisterRequest;
import mg.rkmadagascar.gestionautomobile.entity.User;
import mg.rkmadagascar.gestionautomobile.service.ActivityLogService;
import mg.rkmadagascar.gestionautomobile.service.AuthCookies;
import mg.rkmadagascar.gestionautomobile.service.AuthService;
import mg.rkmadagascar.gestionautomobile.service.JwtService;
import mg.rkmadagascar.gestionautomobile.service.PermissionService;
import mg.rkmadagascar.gestionautomobile.service.RoleNames;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Authentification", description = "Inscription, connexion (JWT) et profil de l'utilisateur connecté")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService service;
    private final JwtService jwtService;
    private final AuthCookies authCookies;
    private final PermissionService permissionService;
    private final ActivityLogService activityLogService;

    @Operation(summary = "Inscrire un client",
            description = "Crée un compte avec le rôle CLIENT et retourne directement un token JWT, aussi posé dans un cookie HttpOnly. Nom, email et mot de passe sont obligatoires (règles de complexité du mot de passe appliquées).")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Compte créé, token JWT retourné"),
            @ApiResponse(responseCode = "400", description = "Nom, email ou mot de passe manquant", content = @Content),
            @ApiResponse(responseCode = "409", description = "Email déjà utilisé", content = @Content),
            @ApiResponse(responseCode = "429", description = "Trop de tentatives, réessayer plus tard", content = @Content)
    })
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@RequestBody RegisterRequest req, HttpServletRequest request) {
        return withSessionCookie(HttpStatus.CREATED, service.register(req, request.getRemoteAddr()));
    }

    @Operation(summary = "Se connecter",
            description = "Authentifie l'utilisateur par email et mot de passe. Retourne un token JWT à envoyer dans l'en-tête Authorization: Bearer <token>, et le pose aussi dans un cookie HttpOnly pour le frontend. Les tentatives répétées sont limitées (429).")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Authentification réussie, token JWT retourné"),
            @ApiResponse(responseCode = "400", description = "Email ou mot de passe manquant", content = @Content),
            @ApiResponse(responseCode = "401", description = "Email ou mot de passe incorrect", content = @Content),
            @ApiResponse(responseCode = "429", description = "Trop de tentatives, réessayer plus tard", content = @Content)
    })
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody LoginRequest req, HttpServletRequest request) {
        User user = service.login(req, request.getRemoteAddr());
        activityLogService.record(user.getId(), user.getEmail(), RoleNames.of(user.getRole()),
                null, "CONNEXION", "Connexion", HttpStatus.OK.value());
        return withSessionCookie(HttpStatus.OK, user);
    }

    @Operation(summary = "Se déconnecter",
            description = "Supprime le cookie d'authentification HttpOnly. Le token JWT lui-même reste valide jusqu'à son expiration.")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Cookie supprimé")
    })
    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, authCookies.clear().toString())
                .build();
    }

    /**
     * Le JWT est posé dans un cookie HttpOnly pour le frontend. Il reste aussi dans
     * le corps de la réponse pour les clients d'API (Postman, tests) qui utilisent
     * l'en-tête Authorization.
     */
    private ResponseEntity<AuthResponse> withSessionCookie(HttpStatus status, User user) {
        AuthResponse response = jwtService.createAuthResponse(user);
        return ResponseEntity.status(status)
                .header(HttpHeaders.SET_COOKIE, authCookies.create(response.accessToken()).toString())
                .body(response);
    }

    @Operation(summary = "Profil de l'utilisateur connecté",
            description = "Retourne les informations de l'utilisateur identifié par le token JWT, avec son rôle.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Profil retourné"),
            @ApiResponse(responseCode = "401", description = "Token absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "404", description = "Utilisateur introuvable", content = @Content)
    })
    @GetMapping("/me")
    public AuthResponse.AuthUser getCurrentUser(@AuthenticationPrincipal UserDetails userDetails) {
        User user = service.getCurrentUser(userDetails.getUsername());
        return permissionService.toAuthUser(user);
    }
}
