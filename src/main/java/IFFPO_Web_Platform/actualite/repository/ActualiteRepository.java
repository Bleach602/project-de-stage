package IFFPO_Web_Platform.actualite.repository;

import IFFPO_Web_Platform.actualite.domain.Actualites;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface ActualiteRepository extends JpaRepository<Actualites, Long> {

    @EntityGraph(attributePaths = "photo")
    @Query("""
        SELECT a
        FROM Actualites a
        WHERE a.dateEXpiration > :maintenant
        ORDER BY a.datePublication DESC
    """)
    Page<Actualites> trouverActualites(@Param("maintenant") LocalDateTime maintenant,
            Pageable pageable
    );


    @EntityGraph(attributePaths = "photo")
    @Query("""
        SELECT a
        FROM Actualites a
        WHERE a.dateEXpiration <= :maintenant
        ORDER BY a.datePublication DESC
    """)
    Page<Actualites> trouverArchives(@Param("maintenant") LocalDateTime maintenant,
            Pageable pageable
    );



    @EntityGraph(attributePaths = "photo")
    @Query("""
        SELECT a
        FROM Actualites a
        WHERE a.dateEXpiration > :maintenant
        AND LOWER(a.titre) LIKE LOWER(CONCAT('%', :motCle, '%'))
        ORDER BY a.datePublication DESC
    """)
    Page<Actualites> rechercherActualites(
            @Param("maintenant") LocalDateTime maintenant,
            @Param("motCle") String motCle,
            Pageable pageable
    );


    @EntityGraph(attributePaths = "photo")
    @Query("""
        SELECT a
        FROM Actualites a
        WHERE a.dateEXpiration <= :maintenant
        AND LOWER(a.titre) LIKE LOWER(CONCAT('%', :motCle, '%'))
        ORDER BY a.datePublication DESC
    """)
    Page<Actualites> rechercherArchives(
            @Param("maintenant") LocalDateTime maintenant,
            @Param("motCle") String motCle,
            Pageable pageable
    );


    /** Charge une actualité et sa photo sans requête secondaire. */
    @EntityGraph(attributePaths = "photo")
    @Query("SELECT a FROM Actualites a WHERE a.id = :id")
    Optional<Actualites> findByIdWithPhoto(@Param("id") Long id);

}
