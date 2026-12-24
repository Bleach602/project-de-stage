package IFFPO_Web_Platform.entity;

import IFFPO_Web_Platform.entity.enums.TypeNotification;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "notification", indexes = {
        @Index(name = "idx_notification_user_created", columnList = "utilisateur_id,date_creation"),
        @Index(name = "idx_notification_user_read", columnList = "utilisateur_id,lue"),
        @Index(name = "idx_notification_expiration", columnList = "date_expiration")
})
public class Notification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "utilisateur_id", nullable = false)
    private Utilisateur utilisateur;

    @Column(nullable = false, length = 160)
    private String titre;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TypeNotification type;

    @Column(length = 100)
    private String permissionRequise;
    @Column(length = 80)
    private String icon;

    @Column(length = 500)
    private String lien;

    @Column(nullable = false)
    private boolean lue = false;

    @Column(name = "date_lecture")
    private LocalDateTime dateLecture;

    @Column(name = "date_creation", nullable = false)
    private LocalDateTime dateCreation;

    @Column(name = "date_expiration", nullable = false)
    private LocalDateTime dateExpiration;

    @PrePersist
    void prePersist() {
        if (dateCreation == null) dateCreation = LocalDateTime.now();
        if (dateExpiration == null) dateExpiration = dateCreation.plusDays(5);
    }

    public Long getId() { return id; }
    public Utilisateur getUtilisateur() { return utilisateur; }
    public void setUtilisateur(Utilisateur utilisateur) { this.utilisateur = utilisateur; }
    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public TypeNotification getType() { return type; }
    public void setType(TypeNotification type) { this.type = type; }
    public String getPermissionRequise() { return permissionRequise; }
    public void setPermissionRequise(String permissionRequise) { this.permissionRequise = permissionRequise; }
    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }
    public String getLien() { return lien; }
    public void setLien(String lien) { this.lien = lien; }
    public boolean isLue() { return lue; }
    public void setLue(boolean lue) { this.lue = lue; }
    public LocalDateTime getDateLecture() { return dateLecture; }
    public void setDateLecture(LocalDateTime dateLecture) { this.dateLecture = dateLecture; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public LocalDateTime getDateExpiration() { return dateExpiration; }
}
