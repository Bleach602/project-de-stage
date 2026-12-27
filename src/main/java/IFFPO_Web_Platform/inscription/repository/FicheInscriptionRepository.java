package IFFPO_Web_Platform.inscription.repository;

import IFFPO_Web_Platform.inscription.domain.FicheInscription;
import IFFPO_Web_Platform.utilisateur.domain.Utilisateur;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.Collection;
import IFFPO_Web_Platform.pdf.domain.StatutGenerationPdf;

@Repository
public interface FicheInscriptionRepository extends JpaRepository<FicheInscription, Long> {

    Optional<FicheInscription> findByUtilisateur(Utilisateur utilisateur);

    Optional<FicheInscription> findByUtilisateur_Email(String email);

    /**
     * Charge toutes les relations utilisées par le PDF avant de quitter
     * le contexte de persistance : aucune requête lazy depuis le worker.
     */
    @EntityGraph(attributePaths = {
            "utilisateur",
            "photoIdentite",
            "specialite",
            "specialite.filiere"
    })
    Optional<FicheInscription> findWithPdfDataById(Long id);

    /**
     * Vérifie le propriétaire au niveau de la requête SQL.
     */
    Optional<FicheInscription> findByIdAndUtilisateur_Email(Long id, String email);

    @Modifying
    @Query("update FicheInscription f set f.statutGenerationPdf = :next where f.id = :id and f.statutGenerationPdf = :expected and f.fichePdf is null and f.utilisateur.email = :email")
    int claimRetry(@Param("id") Long id, @Param("email") String email,
                   @Param("expected") StatutGenerationPdf expected, @Param("next") StatutGenerationPdf next);

    java.util.List<FicheInscription> findAllByStatutGenerationPdfIn(Collection<StatutGenerationPdf> statuts);
}
