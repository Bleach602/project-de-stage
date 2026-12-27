package IFFPO_Web_Platform.formation.repository;

import IFFPO_Web_Platform.formation.domain.Specialite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import java.util.Optional;

import java.util.List;

public interface SpecialiteRepository extends JpaRepository<Specialite, Long> {

    /** Verrouille la spécialité pendant l'attribution d'une référence de candidature. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Specialite s WHERE s.id = :id")
    Optional<Specialite> findByIdForUpdate(@Param("id") Long id);


    List<Specialite> findByFiliereId(Long filiereId);

    boolean existsBySigleIgnoreCase(String sigle);

    boolean existsBySigleIgnoreCaseAndIdNot(String sigle, Long id);

    //Verifie s'il existe des candidatures...
//    boolean existsByIdAndCandidaturesNoEmpty(Long id);


}
