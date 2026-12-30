package mg.rkmadagascar.gestionautomobile.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import mg.rkmadagascar.gestionautomobile.dto.CreateReservationRequest;
import mg.rkmadagascar.gestionautomobile.dto.AdminReservationRequest;
import mg.rkmadagascar.gestionautomobile.dto.ReservationCreatedResponse;
import mg.rkmadagascar.gestionautomobile.entity.Reservation;
import mg.rkmadagascar.gestionautomobile.service.ReservationService;
import mg.rkmadagascar.gestionautomobile.service.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Tag(name = "Réservations", description = "Réservation de véhicules par les clients et gestion par les administrateurs")
@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService service;

    @Operation(summary = "Lister les réservations",
            description = "Un client reçoit uniquement ses propres réservations ; un administrateur reçoit toutes les réservations.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des réservations"),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @GetMapping
    public List<Reservation> getAll(@Parameter(hidden = true) Authentication authentication) {
        return service.findAllForUser(authentication.getName(), canSeeAll(authentication));
    }

    @Operation(summary = "Consulter une réservation",
            description = "Retourne une réservation. Un client ne peut consulter que ses propres réservations.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Réservation retournée"),
            @ApiResponse(responseCode = "404", description = "Réservation introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @GetMapping("/{id}")
    public Reservation getById(@Parameter(description = "Identifiant de la réservation", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id, @Parameter(hidden = true) Authentication authentication) {
        return service.findByIdForUser(id, authentication.getName(), canSeeAll(authentication));
    }

    @Operation(summary = "Réserver un véhicule",
            description = "Crée une réservation pour l'utilisateur connecté sur le véhicule indiqué par carId.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Réservation créée"),
            @ApiResponse(responseCode = "400", description = "carId manquant", content = @Content),
            @ApiResponse(responseCode = "404", description = "Véhicule introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @PostMapping
    public ResponseEntity<ReservationCreatedResponse> create(
            @RequestBody CreateReservationRequest request,
            @Parameter(hidden = true) Authentication authentication) {
        if (request == null || request.carId() == null || request.carId().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "carId est obligatoire");
        }

        Reservation reservation = service.create(request.carId(), authentication.getName());
        ReservationCreatedResponse response = new ReservationCreatedResponse(
                reservation.getId(),
                reservation.getCar().getId(),
                reservation.getStatus().getId(),
                reservation.getStatus().getLibelle(),
                reservation.getReservationDate());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "Créer une réservation pour un client",
            description = "Un administrateur crée une réservation en attente au nom d'un client existant.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Réservation créée"),
            @ApiResponse(responseCode = "400", description = "Voiture ou client invalide", content = @Content),
            @ApiResponse(responseCode = "404", description = "Voiture ou client introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rôle ADMIN requis", content = @Content)
    })
    @PostMapping("/admin")
    @PreAuthorize("hasAuthority('RESERVATIONS_CREER')")
    public ResponseEntity<ReservationCreatedResponse> createForClient(
            @Valid @RequestBody AdminReservationRequest request) {
        Reservation reservation = service.createForClient(request.carId(), request.clientId());
        ReservationCreatedResponse response = new ReservationCreatedResponse(
                reservation.getId(),
                reservation.getCar().getId(),
                reservation.getStatus().getId(),
                reservation.getStatus().getLibelle(),
                reservation.getReservationDate());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "Modifier une réservation",
            description = "Remplace les données d'une réservation. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Réservation mise à jour"),
            @ApiResponse(responseCode = "404", description = "Réservation introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @PutMapping("/{id}")
    public Reservation update(@Parameter(description = "Identifiant de la réservation", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id, @RequestBody Reservation entity) {
        return service.update(id, entity);
    }

    @Operation(summary = "Supprimer une réservation",
            description = "Supprime définitivement une réservation. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Réservation supprimée"),
            @ApiResponse(responseCode = "404", description = "Réservation introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@Parameter(description = "Identifiant de la réservation", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    private boolean canSeeAll(Authentication authentication) {
        return SecurityUtils.hasAuthority(authentication, "RESERVATIONS_CONSULTER");
    }

    @Operation(summary = "Lister les réservations non confirmées",
            description = "Retourne les réservations en attente de confirmation. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Réservations non confirmées"),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @GetMapping("/non-confirmees")
    @PreAuthorize("hasAuthority('RESERVATIONS_CONSULTER')")
public ResponseEntity<List<Reservation>> getReservationsNonConfirmees() {
    return ResponseEntity.ok(
        service.getReservationsNonConfirmees()
    );
}

    @Operation(summary = "Confirmer une réservation",
            description = "Passe la réservation au statut confirmé. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Réservation confirmée"),
            @ApiResponse(responseCode = "404", description = "Réservation introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
@PutMapping("/{id}/confirmer")
@PreAuthorize("hasAuthority('RESERVATIONS_MODIFIER')")
public ResponseEntity<Reservation> confirmerReservation(
        @Parameter(description = "Identifiant de la réservation", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {

    Reservation reservation = service.confirmerReservation(id);

    return ResponseEntity.ok(reservation);
}

    @Operation(summary = "Lister les réservations avec acompte",
            description = "Retourne les réservations confirmées dont la vente est partiellement payée. Une vente totalement payée n'y figure plus. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Réservations avec acompte"),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
@GetMapping("/confirmees")
@PreAuthorize("hasAuthority('RESERVATIONS_CONSULTER')")
public ResponseEntity<List<Reservation>> getReservationsAvecAcompte() {
    return ResponseEntity.ok(
        service.getReservationsAvecAcompte()
    );
}

    @Operation(summary = "Lister les réservations confirmées sans paiement",
            description = "Retourne les réservations confirmées pour lesquelles aucun paiement n'est enregistré : données à vérifier. Réservé aux administrateurs.")
    @GetMapping("/confirmees/sans-paiement")
    @PreAuthorize("hasAuthority('RESERVATIONS_CONSULTER')")
    public ResponseEntity<List<Reservation>> getReservationsConfirmeesSansPaiement() {
        return ResponseEntity.ok(service.getReservationsConfirmeesSansPaiement());
    }

    @Operation(summary = "Annuler une réservation",
            description = "Passe la réservation au statut annulé. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Réservation annulée"),
            @ApiResponse(responseCode = "404", description = "Réservation introuvable", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
@PutMapping("/{id}/annuler")
@PreAuthorize("hasAuthority('RESERVATIONS_MODIFIER')")
public ResponseEntity<Reservation> annulerReservation(
        @Parameter(description = "Identifiant de la réservation", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {

    Reservation reservation = service.annulerReservation(id);

    return ResponseEntity.ok(reservation);
}

    @Operation(summary = "Expirer une réservation",
            description = "Passe au statut annulé (mouvement EXPIRATION) une réservation en attente dont la date "
                    + "d'expiration est dépassée. Réservé aux administrateurs.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Réservation expirée"),
            @ApiResponse(responseCode = "404", description = "Réservation introuvable", content = @Content),
            @ApiResponse(responseCode = "409", description = "Réservation pas en attente ou pas encore expirée", content = @Content),
            @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
            @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
    })
    @PutMapping("/{id}/expirer")
    @PreAuthorize("hasAuthority('RESERVATIONS_MODIFIER')")
    public ResponseEntity<Reservation> expirerReservation(
            @Parameter(description = "Identifiant de la réservation", example = "RES006") @PathVariable String id) {
        return ResponseEntity.ok(service.expirerReservation(id));
    }
}
