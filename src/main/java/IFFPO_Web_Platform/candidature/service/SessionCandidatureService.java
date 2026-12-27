package IFFPO_Web_Platform.candidature.service;

import IFFPO_Web_Platform.candidature.dto.SessionCandidatureDTO;
import org.springframework.data.domain.Page;

import java.util.List;

public interface SessionCandidatureService {

    Page<SessionCandidatureDTO> findSessionPagined(int page, int size);

    SessionCandidatureDTO trouverParId(Long id);

    List<SessionCandidatureDTO> findAllsSessionCandidature();

    SessionCandidatureDTO createSessionCandidature(SessionCandidatureDTO sessionCandidatureDTO);

    SessionCandidatureDTO updateSessionCandidature(
            Long id,
            SessionCandidatureDTO sessionCandidatureDTO
    );

    void openSessionCandidature(Long id);

    void closeSessionCandidature(Long id);

    /** Retourne la session actuellement ouverte. */
    SessionCandidatureDTO getSessionActive();

    /** Vérifie si les candidatures sont ouvertes. */
    boolean isSessionOuverte();
}
