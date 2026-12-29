package mg.rkmadagascar.gestionautomobile.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "hero_slide")
@Getter
@Setter
@Schema(description = "Image du carrousel de la page d'accueil")
public class HeroSlide {

    @Id
    @Column(name = "position")
    @Schema(description = "Place dans le carrousel, de 1 à 5")
    private Integer position;

    @Column(name = "image_url", nullable = false, length = 100)
    private String imageUrl;

    @Column(name = "label", length = 40)
    @Schema(description = "Nom court affiché dans l'onglet", example = "Tucson")
    private String label;

    @Column(name = "title", length = 120)
    private String title;

    @Column(name = "subtitle", length = 160)
    private String subtitle;

    // Simple identifiant : la page d'accueil ignore une voiture qui n'est plus au catalogue.
    @Column(name = "id_car", length = 50)
    @Schema(description = "Voiture ouverte par les boutons (facultatif)")
    private String carId;
}
