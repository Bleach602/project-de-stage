package IFFPO_Web_Platform.repository;

import IFFPO_Web_Platform.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    Page<Notification> findByUtilisateur_EmailAndDateExpirationAfterOrderByDateCreationDesc(
            String email, LocalDateTime maintenant, Pageable pageable);

    long countByUtilisateur_EmailAndLueFalseAndDateExpirationAfter(
            String email, LocalDateTime maintenant);

    Optional<Notification> findByIdAndUtilisateur_Email(Long id, String email);

    @Modifying
    @Query("UPDATE Notification n SET n.lue = true, n.dateLecture = :maintenant " +
           "WHERE n.utilisateur.email = :email AND n.lue = false AND n.dateExpiration > :maintenant")
    int marquerToutesLues(@Param("email") String email, @Param("maintenant") LocalDateTime maintenant);

    @Modifying
    @Query("DELETE FROM Notification n WHERE n.dateExpiration <= :maintenant")
    int supprimerExpirees(@Param("maintenant") LocalDateTime maintenant);
}
