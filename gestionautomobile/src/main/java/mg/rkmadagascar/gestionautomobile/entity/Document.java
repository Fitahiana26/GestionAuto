package mg.rkmadagascar.gestionautomobile.entity;

import jakarta.persistence.*;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;

@Entity
@Table(name = "document")
@Getter
@Setter
public class Document {

    @Id
    @Column(name = "id", length = 50)
    private String id;

    @Column(name = "document", columnDefinition = "TEXT")
    private String document;

    @Column(name = "file_name", length = 255)
    private String name;

    @Column(name = "content_type", length = 100)
    private String contentType;

    @Column(name = "date_doc")
    private LocalDate dateDoc;

    @ManyToOne
    @JoinColumn(name = "id_sale", nullable = false)
    private Sale sale;

    @PrePersist
    void generateId() {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }
    }
}
