package IFFPO_Web_Platform.pdf.queue;

import IFFPO_Web_Platform.inscription.domain.FicheInscription;
import IFFPO_Web_Platform.pdf.domain.StatutGenerationPdf;
import IFFPO_Web_Platform.inscription.repository.FicheInscriptionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Les tâches @Async résident en mémoire. Si l'application s'arrête,
 * les traitements non terminés sont rendus relançables au prochain démarrage.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PdfGenerationRecovery {

    private final FicheInscriptionRepository ficheRepository;

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void markInterruptedGenerationsAsFailed() {
        List<FicheInscription> interrupted = ficheRepository.findAllByStatutGenerationPdfIn(
                List.of(StatutGenerationPdf.EN_ATTENTE, StatutGenerationPdf.EN_COURS)
        );

        if (interrupted.isEmpty()) {
            return;
        }

        interrupted.forEach(fiche -> fiche.setStatutGenerationPdf(StatutGenerationPdf.ECHEC));
        ficheRepository.saveAll(interrupted);
        log.warn("{} génération(s) PDF interrompue(s) marquée(s) en échec après redémarrage.",
                interrupted.size());
    }
}
