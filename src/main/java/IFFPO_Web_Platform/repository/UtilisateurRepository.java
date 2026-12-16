package IFFPO_Web_Platform.repository;

import IFFPO_Web_Platform.entity.Utilisateur;
import IFFPO_Web_Platform.entity.enums.StatutCompte;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long>,
        JpaSpecificationExecutor<Utilisateur> {

    @Query("SELECT u FROM Utilisateur u " +
            "LEFT JOIN FETCH u.role r " +
            "LEFT JOIN FETCH r.permissions " +
            "WHERE u.email = :email")
    Optional<Utilisateur> findByEmail(@Param("email") String email); // For DataInitializer...

    /**
     * Incrémente atomiquement le compteur et bloque le compte au seuil défini.
     * La mise à jour ne concerne que les comptes encore actifs.
     */
    @Modifying
    @Query("""
            UPDATE Utilisateur u
            SET u.tentativesConnexionEchouees = u.tentativesConnexionEchouees + 1,
                u.statutCompte = CASE
                    WHEN u.tentativesConnexionEchouees + 1 >= :limite
                    THEN :statutBloque
                    ELSE u.statutCompte
                END
            WHERE LOWER(u.email) = LOWER(:email)
              AND u.statutCompte = :statutActif
            """)
    int enregistrerEchecConnexion(
            @Param("email") String email,
            @Param("limite") int limite,
            @Param("statutActif") StatutCompte statutActif,
            @Param("statutBloque") StatutCompte statutBloque
    );

    /**
     * Remet à zéro le compteur après une authentification réussie.
     */
    @Modifying
    @Query("""
            UPDATE Utilisateur u
            SET u.tentativesConnexionEchouees = 0
            WHERE LOWER(u.email) = LOWER(:email)
              AND u.statutCompte = :statutActif
            """)
    int reinitialiserEchecsConnexion(
            @Param("email") String email,
            @Param("statutActif") StatutCompte statutActif
    );

    // JpaSpecificationExecutor : combine les filtres optionnels.

    // METHODES POUR LES STATS
    long countByRole_Intitule(String intitule);

    @Query("SELECT u.dateInscription FROM Utilisateur u " +
            "WHERE u.role.intitule = :intitule AND u.dateInscription BETWEEN :debut AND :fin")
    List<LocalDateTime> findDatesInscriptionParRoleEntrePeriode(
            @Param("intitule") String intitule,
            @Param("debut") LocalDateTime debut,
            @Param("fin") LocalDateTime fin
    );

    // BLOQUER COMPTE APRES 03 JOURS SANS SOUMISSION DE CANDIDATURE
    List<Utilisateur> findByRole_IntituleAndStatutCompteAndDateInscriptionBefore(
            String intitule, StatutCompte statut, LocalDateTime avant
    );

    // Récupérer les utilisateurs possédant une permission donnée.
    @Query("""
            SELECT DISTINCT u
            FROM Utilisateur u
            JOIN u.role r
            JOIN r.permissions p
            WHERE p.nom = :permission
            """)
    List<Utilisateur> findUtilisateursAvecPermission(@Param("permission") String permission);

    // Filtrage des utilisateurs éligibles à la suppression de compte.
    @Modifying
    @Query("""
            DELETE FROM Utilisateur u
            WHERE u.dateInscription < :limit
              AND NOT EXISTS (
                  SELECT 1 FROM FicheInscription f
                  WHERE f.utilisateur.id = u.id
              )
              AND NOT EXISTS (
                  SELECT 1 FROM Candidature c
                  WHERE c.utilisateur.id = u.id
              )
              AND u.role.id = 1
            """)
    int findUserEligibleForDeletion(@Param("limit") LocalDateTime limit);
}