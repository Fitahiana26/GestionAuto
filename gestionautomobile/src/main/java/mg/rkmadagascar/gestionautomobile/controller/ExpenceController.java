package mg.rkmadagascar.gestionautomobile.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import mg.rkmadagascar.gestionautomobile.dto.ExpenseCarTotal;
import mg.rkmadagascar.gestionautomobile.dto.ExpenseImage;
import mg.rkmadagascar.gestionautomobile.dto.ExpenseRequest;
import mg.rkmadagascar.gestionautomobile.entity.Expence;
import mg.rkmadagascar.gestionautomobile.service.ExpenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Tag(name = "Dépenses", description = "Suivi des dépenses liées aux véhicules (administrateurs)")
@RestController
@RequestMapping("/api/expences")
@RequiredArgsConstructor
public class ExpenceController {

        private final ExpenceService service;

        @Operation(summary = "Rechercher des dépenses", description = "Retourne les dépenses correspondant aux filtres fournis ; tous les filtres sont optionnels et se cumulent. Réservé aux administrateurs.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Dépenses retournées"),
                        @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
                        @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
        })
        @GetMapping
        public List<Expence> findByFilters(
                        @Parameter(description = "Identifiant de la dépense") @RequestParam(required = false) String id,
                        @Parameter(description = "Montant exact", example = "150000") @RequestParam(required = false) BigDecimal amount,
                        @Parameter(description = "Date de début (AAAA-MM-JJ)", example = "2025-01-01") @RequestParam(required = false) LocalDate dateStart,
                        @Parameter(description = "Date de fin (AAAA-MM-JJ)", example = "2025-12-31") @RequestParam(required = false) LocalDate dateEnd,
                        @Parameter(description = "Texte contenu dans la description") @RequestParam(required = false) String description,
                        @Parameter(description = "Identifiant du véhicule") @RequestParam(required = false) String idCar,
                        @Parameter(description = "Identifiant de la catégorie de dépense") @RequestParam(required = false) String idExpenseCategory) {
                id = normalize(id);
                description = normalize(description);
                idCar = normalize(idCar);
                idExpenseCategory = normalize(idExpenseCategory);

                if (id == null
                                && amount == null
                                && dateStart == null
                                && dateEnd == null
                                && description == null
                                && idCar == null
                                && idExpenseCategory == null) {
                        return service.findAll();
                }

                return service.findByFilters(
                                id, amount, dateStart, dateEnd,
                                description, idCar, idExpenseCategory);
        }

        private String normalize(String value) {
                return StringUtils.hasText(value) ? value.trim() : null;
        }

        @Operation(summary = "Consulter une dépense", description = "Retourne une dépense à partir de son identifiant. Réservé aux administrateurs.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Dépense retournée"),
                        @ApiResponse(responseCode = "404", description = "Dépense introuvable", content = @Content),
                        @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
                        @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
        })
        @GetMapping("/{id}")
        public Expence getById(
                        @Parameter(description = "Identifiant de la dépense", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
                return service.findById(id);
        }

        @Operation(summary = "Image d'une dépense", description = "Retourne le justificatif (base64) d'une dépense. Réservé aux administrateurs.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Image retournée"),
                        @ApiResponse(responseCode = "404", description = "Dépense ou image introuvable", content = @Content),
                        @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
                        @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
        })
        @GetMapping("/{id}/image")
        public ExpenseImage getImage(@Parameter(description = "Identifiant de la dépense") @PathVariable String id) {
                return service.getImage(id);
        }

        @Operation(summary = "Modifier une dépense", description = "Remplace les données d'une dépense. Si aucune image n'est fournie, l'image existante est conservée. Réservé aux administrateurs.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Dépense mise à jour"),
                        @ApiResponse(responseCode = "404", description = "Dépense introuvable", content = @Content),
                        @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
                        @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
        })
        @PutMapping("/{id}")
        public Expence update(
                        @Parameter(description = "Identifiant de la dépense", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id,
                        @RequestBody Expence entity) {
                return service.update(id, entity);
        }

        @Operation(summary = "Supprimer une dépense", description = "Supprime définitivement une dépense. Réservé aux administrateurs.")
        @ApiResponses({
                        @ApiResponse(responseCode = "204", description = "Dépense supprimée"),
                        @ApiResponse(responseCode = "404", description = "Dépense introuvable", content = @Content),
                        @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
                        @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
        })
        @DeleteMapping("/{id}")
        public ResponseEntity<Void> delete(
                        @Parameter(description = "Identifiant de la dépense", example = "b1f0c9a2-0000-0000-0000-000000000000") @PathVariable String id) {
                service.delete(id);
                return ResponseEntity.noContent().build();
        }

        @Operation(summary = "Enregistrer une dépense", description = "Crée une dépense avec une catégorie obligatoire, un véhicule et une image facultatifs. Réservé aux administrateurs.")
        @ApiResponses({
                        @ApiResponse(responseCode = "201", description = "Dépense créée"),
                        @ApiResponse(responseCode = "400", description = "Données invalides", content = @Content),
                        @ApiResponse(responseCode = "404", description = "Véhicule ou catégorie introuvable", content = @Content),
                        @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
                        @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
        })
        @PostMapping
        @ResponseStatus(HttpStatus.CREATED)
        public Expence create(@RequestBody ExpenseRequest request) {
                return service.create(request);
        }

        @Operation(summary = "Total des dépenses par véhicule", description = "Retourne, pour chaque véhicule, le coût total de ses dépenses. Réservé aux administrateurs.")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Totaux des dépenses par véhicule"),
                        @ApiResponse(responseCode = "401", description = "Token JWT absent, invalide ou expiré", content = @Content),
                        @ApiResponse(responseCode = "403", description = "Accès refusé : rôle insuffisant", content = @Content)
        })
        @GetMapping("/total-by-car")
        public List<ExpenseCarTotal> getTotalExpenseByCar() {
                return service.getTotalExpenseByCar();
        }
}