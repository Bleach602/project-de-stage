package IFFPO_Web_Platform.service;

import IFFPO_Web_Platform.entity.FicheInscription;
import IFFPO_Web_Platform.entity.enums.StatutGenerationPdf;
import IFFPO_Web_Platform.repository.FicheInscriptionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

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

        // Le navigateur ne reçoit le nouvel état qu'après validation effective en base.
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    events.publish(ficheId, status);
                }
            });
        } else {
            events.publish(ficheId, status);
        }
    }
}
