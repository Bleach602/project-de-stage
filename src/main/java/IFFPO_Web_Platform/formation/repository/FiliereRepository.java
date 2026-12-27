package IFFPO_Web_Platform.formation.repository;

import IFFPO_Web_Platform.formation.domain.Filiere;
import IFFPO_Web_Platform.formation.domain.StatutFiliere;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface FiliereRepository extends JpaRepository<Filiere, Long> {

    boolean existsByNom(String nom);
    boolean existsBySigle(String nom);

    List<Filiere> findByStatutFiliere(StatutFiliere statutFiliere);

    @EntityGraph(attributePaths = {"specialites"})
    @Query("SELECT DISTINCT f FROM Filiere f ORDER BY f.id DESC")
    List<Filiere> findAllWithSpecialites();

    //METHODES POUR LES STATS
    long countByStatutFiliere(StatutFiliere statutFiliere);

    /** Regroupe les filières par statut pour éviter deux comptages séparés. */
    @Query("SELECT f.statutFiliere, COUNT(f) FROM Filiere f GROUP BY f.statutFiliere")
    List<Object[]> compterFilieresParStatut();
}
