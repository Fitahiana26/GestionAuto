package mg.rkmadagascar.gestionautomobile.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "expense_category")
@Getter
@Setter
@Schema(description = "Catégorie de dépense")
public class ExpenseCategory {

    @Id
    @Column(name = "id", length = 50)
    @Schema(description = "Identifiant unique, généré par le serveur à la création", example = "b1f0c9a2-0000-0000-0000-000000000000")
    private String id;

    @Column(name = "name_category", length = 50)
    private String nameCategory;

    @Column(name = "noticed", length = 50)
    private String noticed;

    @JsonIgnore
    @OneToMany(mappedBy = "expenseCategory")
    private List<Expence> expences = new ArrayList<>();

    @PrePersist
    void generateId() {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }
    }
}
