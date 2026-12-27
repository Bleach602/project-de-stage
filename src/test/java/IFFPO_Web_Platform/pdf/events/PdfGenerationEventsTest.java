package IFFPO_Web_Platform.pdf.events;

import IFFPO_Web_Platform.pdf.domain.StatutGenerationPdf;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import static org.junit.jupiter.api.Assertions.*;

class PdfGenerationEventsTest {
    @Test void rejectsInvalidConfiguration() {
        assertThrows(IllegalStateException.class, () -> new PdfGenerationEvents(0, 1000, 1000));
        assertThrows(IllegalStateException.class, () -> new PdfGenerationEvents(1, 0, 1000));
        assertThrows(IllegalStateException.class, () -> new PdfGenerationEvents(1, 1000, 999));
    }

    @Test void enforcesCapacityAndAllowsReplacement() {
        PdfGenerationEvents events = new PdfGenerationEvents(1, 10000, 1000);
        SseEmitter first = events.subscribe(1L, StatutGenerationPdf.EN_ATTENTE);
        assertNotNull(first);
        assertThrows(IllegalStateException.class, () -> events.subscribe(2L, StatutGenerationPdf.EN_ATTENTE));
        SseEmitter replacement = events.subscribe(1L, StatutGenerationPdf.EN_COURS);
        assertNotSame(first, replacement);
        assertThrows(IllegalStateException.class, () -> events.subscribe(2L, StatutGenerationPdf.EN_ATTENTE));
    }

    @Test void unknownSubscriberIsIgnored() {
        PdfGenerationEvents events = new PdfGenerationEvents(1, 10000, 1000);
        assertDoesNotThrow(() -> events.publish(99L, StatutGenerationPdf.TERMINEE));
    }
}
