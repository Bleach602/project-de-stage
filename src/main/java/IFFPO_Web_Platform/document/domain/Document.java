package IFFPO_Web_Platform.document.domain;

import IFFPO_Web_Platform.inscription.domain.FicheInscription;
import IFFPO_Web_Platform.candidature.domain.Candidature;
import IFFPO_Web_Platform.actualite.domain.Actualites;
import IFFPO_Web_Platform.formation.domain.Formateur;




import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "document")
public class Document {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TypeDocument typeDocument;

    private String nomFichier;

    @Column(name = "storage_key", length = 1000, unique = true)
    private String storageKey;

    @Column(name = "storage_provider", length = 30)
    private String storageProvider;

    @Column(name = "content_type", length = 150)
    private String contentType;

    @Column(name = "is_public", nullable = false, columnDefinition = "boolean default false")
    private boolean isPublic = false;

    @OneToOne(mappedBy = "photoIdentite")
    private FicheInscription ficheInscription;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "candidature_id")
    private Candidature candidature;

    @OneToOne(mappedBy = "photo")
    private Formateur formateur;

    @OneToOne(mappedBy = "photo")
    private Actualites actualites;

    private LocalDateTime dateModification;
    private LocalDateTime dateCreation;

    public Document() {}

    @PrePersist
    public void prePersist() {
        this.dateCreation = LocalDateTime.now();
        this.dateModification = LocalDateTime.now();
    }

    @PreUpdate
    public void preUpdate() {
        this.dateModification = LocalDateTime.now();
    }
}
