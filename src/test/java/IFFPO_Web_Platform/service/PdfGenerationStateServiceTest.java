package IFFPO_Web_Platform.service;

import IFFPO_Web_Platform.entity.FicheInscription;
import IFFPO_Web_Platform.entity.enums.StatutGenerationPdf;
import IFFPO_Web_Platform.repository.FicheInscriptionRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PdfGenerationStateServiceTest {
    private final FicheInscriptionRepository repository = mock(FicheInscriptionRepository.class);
    private final PdfGenerationEvents events = mock(PdfGenerationEvents.class);
    private final PdfGenerationStateService service = new PdfGenerationStateService(repository, events);

    @BeforeEach void begin() { TransactionSynchronizationManager.initSynchronization(); }
    @AfterEach void cleanup() { TransactionSynchronizationManager.clearSynchronization(); }

    @Test void retryPublishesOnlyAfterCommit() {
        when(repository.claimRetry(1L, "candidate@example.test", StatutGenerationPdf.ECHEC,
                StatutGenerationPdf.EN_ATTENTE)).thenReturn(1);
        assertTrue(service.claimRetry(1L, "candidate@example.test"));
        verifyNoInteractions(events);
        TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
        verify(events).publish(1L, StatutGenerationPdf.EN_ATTENTE);
    }

    @Test void rejectedRetryDoesNotPublish() {
        when(repository.claimRetry(1L, "candidate@example.test", StatutGenerationPdf.ECHEC,
                StatutGenerationPdf.EN_ATTENTE)).thenReturn(0);
        assertFalse(service.claimRetry(1L, "candidate@example.test"));
        assertTrue(TransactionSynchronizationManager.getSynchronizations().isEmpty());
        verifyNoInteractions(events);
    }

    @Test void updatePersistsAndPublishesAfterCommit() {
        FicheInscription fiche = new FicheInscription();
        when(repository.findById(1L)).thenReturn(Optional.of(fiche));
        service.update(1L, StatutGenerationPdf.EN_COURS);
        assertEquals(StatutGenerationPdf.EN_COURS, fiche.getStatutGenerationPdf());
        verify(repository).save(fiche);
        verifyNoInteractions(events);
        TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
        verify(events).publish(1L, StatutGenerationPdf.EN_COURS);
    }

    @Test void missingFicheDoesNotPublish() {
        when(repository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(IllegalStateException.class, () -> service.update(1L, StatutGenerationPdf.ECHEC));
        verifyNoInteractions(events);
    }
}
