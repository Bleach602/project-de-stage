package IFFPO_Web_Platform.pdf.queue;

import IFFPO_Web_Platform.inscription.domain.FicheInscription;
import IFFPO_Web_Platform.pdf.domain.StatutGenerationPdf;
import IFFPO_Web_Platform.inscription.repository.FicheInscriptionRepository;
import IFFPO_Web_Platform.pdf.generation.PdfGeneratorService;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.util.Optional;

import static org.mockito.Mockito.*;

class PdfGenerationWorkerTest {
    private final FicheInscriptionRepository repository = mock(FicheInscriptionRepository.class);
    private final PdfGeneratorService generator = mock(PdfGeneratorService.class);
    private final PdfGenerationStateService state = mock(PdfGenerationStateService.class);
    private final PdfGenerationWorker worker = new PdfGenerationWorker(repository, generator, state);

    @Test void successfulGenerationChangesStatesInOrder() {
        FicheInscription fiche = new FicheInscription();
        when(repository.findWithPdfDataById(1L)).thenReturn(Optional.of(fiche));
        worker.generate(1L);
        InOrder order = inOrder(state, generator);
        order.verify(state).update(1L, StatutGenerationPdf.EN_COURS);
        order.verify(generator).genererPdf(fiche);
        order.verify(state).update(1L, StatutGenerationPdf.TERMINEE);
        order.verifyNoMoreInteractions();
    }

    @Test void generationFailureIsRecordedWithoutCompletion() {
        FicheInscription fiche = new FicheInscription();
        when(repository.findWithPdfDataById(1L)).thenReturn(Optional.of(fiche));
        doThrow(new IllegalStateException("storage")).when(generator).genererPdf(fiche);
        worker.generate(1L);
        InOrder order = inOrder(state, generator);
        order.verify(state).update(1L, StatutGenerationPdf.EN_COURS);
        order.verify(generator).genererPdf(fiche);
        order.verify(state).update(1L, StatutGenerationPdf.ECHEC);
        verify(state, never()).update(1L, StatutGenerationPdf.TERMINEE);
    }

    @Test void missingFicheDoesNotGenerate() {
        when(repository.findWithPdfDataById(1L)).thenReturn(Optional.empty());
        worker.generate(1L);
        verifyNoInteractions(generator);
        verify(state).update(1L, StatutGenerationPdf.ECHEC);
    }
}
