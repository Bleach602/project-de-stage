package IFFPO_Web_Platform.service;

import IFFPO_Web_Platform.entity.FicheInscription;
import IFFPO_Web_Platform.entity.enums.StatutGenerationPdf;
import IFFPO_Web_Platform.repository.FicheInscriptionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PdfGenerationStateService {

    private final FicheInscriptionRepository ficheRepository;
    private final PdfGenerationEvents events;

    @Transactional
    public void update(Long ficheId, StatutGenerationPdf status) {
        FicheInscription fiche = ficheRepository.findById(ficheId)
                .orElseThrow(() -> new IllegalStateException("Fiche introuvable."));
        fiche.setStatutGenerationPdf(status);
        ficheRepository.save(fiche);
        events.publish(ficheId, status);
    }
}
