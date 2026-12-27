package IFFPO_Web_Platform.candidature.repository;

import IFFPO_Web_Platform.candidature.domain.Candidature;
import IFFPO_Web_Platform.formation.domain.Specialite;
import IFFPO_Web_Platform.utilisateur.domain.Utilisateur;
import IFFPO_Web_Platform.candidature.domain.StatutCandidature;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Collection;
import java.util.Optional;

public interface CandidatureRepository extends JpaRepository<Candidature, Long>,
        JpaSpecificationExecutor<Candidature> {

    /**
     * Charge en une seule requête les relations utilisées dans le tableau paginé.
     * Uniquement des relations to-one sont chargées ici afin de préserver la pagination SQL.
     */
    @Override
    @EntityGraph(attributePaths = {
            "utilisateur",
            "specialite",
            "specialite.filiere",
            "sessionCandidature"
    })
    Page<Candidature> findAll(Specification<Candidature> specification, Pageable pageable);

    Optional<Candidature> findByReference(String reference);
    /** Dernière référence attribuée pour une spécialité et une année données. */
    Optional<Candidature> findTopByReferenceStartingWithOrderByReferenceDesc(String prefix);

    long countBySessionCandidature_AnneeAcademique(String anneeAcademique);

    /**
     * Compte le nombre de candidatures déposées par un utilisateur.
     */
    long countByUtilisateur(Utilisateur utilisateur);

    /**
     * Vérifie si un candidat a déjà postulé
     * pour une spécialité donnée.
     */
    boolean existsByUtilisateurAndSpecialite(
            Utilisateur utilisateur,
            Specialite specialite);

    Optional<Candidature>
    findFirstByUtilisateurOrderByDateCandidatureDesc(
            Utilisateur utilisateur);


    // --------  fadil --------------

    long countByUtilisateurAndStatutCandidatureIn(Utilisateur utilisateur, List<StatutCandidature> statutCandidatures);

    long countByStatutCandidatureAndNombreTentativesCorrectionGreaterThan(StatutCandidature statut, int seuil);


    //METHODES POUR LES STATS(04)
    long countByStatutCandidature(StatutCandidature statutCandidature);

    /** Agrège tous les statuts en une seule requête pour le tableau de bord général. */
    @Query("SELECT c.statutCandidature, COUNT(c) FROM Candidature c GROUP BY c.statutCandidature")
    List<Object[]> compterCandidaturesParStatut();

    /** Agrège les statuts sans dépendre de la pagination ni du filtre de statut courant. */
    @Query("SELECT c.statutCandidature, COUNT(c) FROM Candidature c " +
            "LEFT JOIN c.specialite s LEFT JOIN s.filiere f " +
            "WHERE (:sessionId IS NULL OR c.sessionCandidature.id = :sessionId) " +
            "AND (:filiereId IS NULL OR f.id = :filiereId) " +
            "AND (:specialiteId IS NULL OR s.id = :specialiteId) " +
            "GROUP BY c.statutCandidature")
    List<Object[]> compterCandidaturesParStatutAvecFiltres(
            @Param("sessionId") Long sessionId,
            @Param("filiereId") Long filiereId,
            @Param("specialiteId") Long specialiteId
    );

    /** Ne charge que les candidatures susceptibles de générer une notification admin. */
    @EntityGraph(attributePaths = {"utilisateur", "specialite"})
    List<Candidature> findByStatutCandidatureInOrderByDateCandidatureDesc(
            Collection<StatutCandidature> statuts
    );

    long countByStatutCandidatureAndDateCandidatureBetween(StatutCandidature statutCandidature, LocalDate debut, LocalDate fin);

    /** Agrège les statuts sur une période en une seule requête. */
    @Query("SELECT c.statutCandidature, COUNT(c) FROM Candidature c " +
            "WHERE c.dateCandidature BETWEEN :debut AND :fin " +
            "GROUP BY c.statutCandidature")
    List<Object[]> compterCandidaturesParStatutEtPeriode(
            @Param("debut") LocalDate debut,
            @Param("fin") LocalDate fin
    );

    @Query("SELECT c.dateCandidature FROM Candidature c WHERE c.dateCandidature BETWEEN :debut AND :fin")
    List<LocalDate> findDatesCandidatureEntrePeriode(@Param("debut") LocalDate debut, @Param("fin") LocalDate fin);

    @Query("SELECT f.nom, COUNT(c) FROM Candidature c JOIN c.specialite s JOIN s.filiere f " +
            "WHERE c.dateCandidature BETWEEN :debut AND :fin " +
            "GROUP BY f.nom ORDER BY COUNT(c) DESC")
    List<Object[]> countCandidaturesParFiliere(@Param("debut") LocalDate debut, @Param("fin") LocalDate fin);


    @Query("SELECT c FROM Candidature c " +
            "WHERE c.statutCandidature = :statut " +
            "AND c.nombreTentativesCorrection > 0")
    List<Candidature> findCorrigeesEnAttenteRelecture(
            @Param("statut") StatutCandidature statut);


}
