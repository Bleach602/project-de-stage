package IFFPO_Web_Platform.candidature.repository;

import IFFPO_Web_Platform.candidature.domain.SessionCandidature;
import IFFPO_Web_Platform.candidature.domain.StatutSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SessionRepository extends JpaRepository<SessionCandidature, Long> {

    boolean existsByAnneeAcademique(String anneeAcademique);

    boolean existsByStatutSession(StatutSession statutSession);

    Optional<SessionCandidature> findByStatutSession(StatutSession statutSession);
}
