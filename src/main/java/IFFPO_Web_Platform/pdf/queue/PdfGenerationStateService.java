package IFFPO_Web_Platform.pdf.queue;

import IFFPO_Web_Platform.inscription.domain.FicheInscription;
import IFFPO_Web_Platform.pdf.domain.StatutGenerationPdf;
import IFFPO_Web_Platform.inscription.repository.FicheInscriptionRepository;
import IFFPO_Web_Platform.pdf.events.PdfGenerationEvents;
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
    public boolean claimRetry(Long ficheId, String email) {
        int changed = ficheRepository.claimRetry(ficheId, email, StatutGenerationPdf.ECHEC, StatutGenerationPdf.EN_ATTENTE);
        if (changed == 1) publishAfterCommit(ficheId, StatutGenerationPdf.EN_ATTENTE);
        return changed == 1;
    }

    @Transactional
    public void update(Long ficheId, StatutGenerationPdf status) {
        FicheInscription fiche = ficheRepository.findById(ficheId)
                .orElseThrow(() -> new IllegalStateException("Fiche introuvable."));
        fiche.setStatutGenerationPdf(status);
        ficheRepository.save(fiche);

        publishAfterCommit(ficheId, status);
    }

    private void publishAfterCommit(Long ficheId, StatutGenerationPdf status) {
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
