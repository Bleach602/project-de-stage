package IFFPO_Web_Platform.notification.repository;

import IFFPO_Web_Platform.notification.domain.Notification;
import org.springframework.data.domain.Page; import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*; import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime; import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {


 Page<Notification> findByUtilisateur_EmailAndDateExpirationAfterOrderByDateCreationDesc(String email, LocalDateTime maintenant, Pageable pageable);

 long countByUtilisateur_EmailAndLueFalseAndDateExpirationAfter(String email, LocalDateTime maintenant);

 Optional<Notification> findByIdAndUtilisateur_Email(Long id, String email);

 @Query("SELECT n FROM Notification n " +
         "WHERE n.utilisateur.email = :email AND n.dateExpiration > :now AND (n.permissionRequise IS NULL OR EXISTS (SELECT p.id FROM Utilisateur u JOIN u.role r JOIN r.permissions p WHERE u = n.utilisateur AND p.nom = n.permissionRequise)) ORDER BY n.dateCreation DESC, n.id DESC")
 Page<Notification> visibles(@Param("email") String email, @Param("now") LocalDateTime now, Pageable pageable);

 @Query("SELECT count(n) FROM Notification n " +
         "WHERE n.utilisateur.email = :email AND n.dateExpiration > :now AND (n.permissionRequise IS NULL OR EXISTS (SELECT p.id FROM Utilisateur u JOIN u.role r JOIN r.permissions p WHERE u = n.utilisateur AND p.nom = n.permissionRequise)) AND n.lue = false")
 long compterVisibles(@Param("email") String email, @Param("now") LocalDateTime now);

 @Query("SELECT n FROM Notification n WHERE n.id = :id " +
         "AND n.utilisateur.email = :email AND n.dateExpiration > :now AND (n.permissionRequise IS NULL OR EXISTS (SELECT p.id FROM Utilisateur u JOIN u.role r JOIN r.permissions p WHERE u = n.utilisateur AND p.nom = n.permissionRequise))")
 Optional<Notification> visible(@Param("id") Long id,
                                @Param("email") String email, @Param("now") LocalDateTime now);


 @Modifying @Query("UPDATE Notification n SET n.lue = true, n.dateLecture = :now WHERE" +
         " n.id IN (SELECT v.id FROM Notification v WHERE v.utilisateur.email = :email " +
         "AND v.dateExpiration > :now AND v.lue = false AND (v.permissionRequise IS NULL OR EXISTS (SELECT p.id FROM Utilisateur u JOIN u.role r JOIN r.permissions p WHERE u = v.utilisateur AND p.nom = v.permissionRequise)))")

 int marquerToutesLues(@Param("email") String email, @Param("now") LocalDateTime now);
 @Modifying @Query("DELETE FROM Notification n WHERE n.id IN (SELECT v.id FROM " +
         "Notification v WHERE v.utilisateur.email = :email AND v.dateExpiration > :now AND (v.permissionRequise IS NULL OR EXISTS (SELECT p.id FROM Utilisateur u JOIN u.role r JOIN r.permissions p WHERE u = v.utilisateur AND p.nom = v.permissionRequise)))")

 int supprimerToutes(@Param("email") String email, @Param("now") LocalDateTime now);


 @Modifying @Query("DELETE FROM Notification n WHERE n.dateExpiration <= :maintenant")
 int supprimerExpirees(@Param("maintenant") LocalDateTime maintenant);
}
