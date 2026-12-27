package IFFPO_Web_Platform.notification.domain;

import IFFPO_Web_Platform.utilisateur.domain.Utilisateur;
import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;


@Data
@Entity
@Table(name = "notification", indexes = {
 @Index(name = "idx_notification_user_created", columnList = "utilisateur_id,date_creation"),
 @Index(name = "idx_notification_user_read", columnList = "utilisateur_id,lue"),
 @Index(name = "idx_notification_expiration", columnList = "date_expiration")
})
public class Notification {

 @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
 private Long id;

 @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "utilisateur_id", nullable = false)
 private Utilisateur utilisateur;

 @Column(nullable = false, length = 160)
 private String titre;

 @Column(nullable = false, columnDefinition = "TEXT")
 private String message;

 @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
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

 @PrePersist void prePersist()
 { if (dateCreation == null) dateCreation = LocalDateTime.now();

  if (dateExpiration == null) dateExpiration = dateCreation.plusDays(5);
 }


}
