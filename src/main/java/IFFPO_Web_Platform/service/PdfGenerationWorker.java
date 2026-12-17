package IFFPO_Web_Platform.service;

import IFFPO_Web_Platform.entity.FicheInscription;
import IFFPO_Web_Platform.entity.enums.StatutGenerationPdf;
import IFFPO_Web_Platform.repository.FicheInscriptionRepository;
import IFFPO_Web_Platform.service.PdfGeneratorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class PdfGenerationWorker {

    private final FicheInscriptionRepository ficheRepository;
    private final PdfGeneratorService pdfGeneratorService;
    private final PdfGenerationStateService stateService;

    @Async("pdfGenerationExecutor")
    public void generate(Long ficheId) {
        try {
            FicheInscription fiche = ficheRepository.findWithPdfDataById(ficheId)
                    .orElseThrow(() -> new IllegalStateException("Fiche introuvable."));
            stateService.update(ficheId, StatutGenerationPdf.EN_COURS);

            // Le moteur PDF et son rendu Cloudinary existants sont conservés.
            pdfGeneratorService.genererPdf(fiche);

            stateService.update(ficheId, StatutGenerationPdf.TERMINEE);
            log.info("Génération PDF terminée pour la fiche {}", ficheId);
        } catch (Exception exception) {
            log.error("Échec de génération PDF pour la fiche {}", ficheId, exception);
            try {
                stateService.update(ficheId, StatutGenerationPdf.ECHEC);
            } catch (Exception stateException) {
                log.error("Impossible d'enregistrer l'échec PDF pour la fiche {}", ficheId, stateException);
            }
        }
    }
}
