package IFFPO_Web_Platform.pdf.events;

import IFFPO_Web_Platform.pdf.domain.StatutGenerationPdf;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Un seul flux SSE par fiche. Les événements sont envoyés uniquement
 * lors d'un changement d'état, sans interrogation périodique.
 */
@Slf4j
@Component
public class PdfGenerationEvents {

    private final int maxConnections;
    private final long timeoutMs;
    private final long reconnectDelayMs;
    private final ConcurrentHashMap<Long, SseEmitter> emitters = new ConcurrentHashMap<>();

    public PdfGenerationEvents(
            @Value("${app.pdf.sse.max-connections:100}") int maxConnections,
            @Value("${app.pdf.sse.timeout-ms:300000}") long timeoutMs,
            @Value("${app.pdf.sse.reconnect-delay-ms:10000}") long reconnectDelayMs) {
        if (maxConnections < 1 || timeoutMs < 1 || reconnectDelayMs < 1000) {
            throw new IllegalStateException("Configuration SSE PDF invalide.");
        }
        this.maxConnections = maxConnections;
        this.timeoutMs = timeoutMs;
        this.reconnectDelayMs = reconnectDelayMs;
    }

    public SseEmitter subscribe(Long ficheId, StatutGenerationPdf currentStatus) {
        SseEmitter emitter = new SseEmitter(timeoutMs);
        emitter.onCompletion(() -> remove(ficheId, emitter));
        emitter.onTimeout(() -> {
            remove(ficheId, emitter);
            emitter.complete();
        });
        emitter.onError(error -> remove(ficheId, emitter));

        SseEmitter previous;
        synchronized (this) {
            previous = emitters.get(ficheId);
            if (previous == null && emitters.size() >= maxConnections) {
                throw new IllegalStateException("Capacité maximale de suivi atteinte.");
            }
            emitters.put(ficheId, emitter);
        }

        if (previous != null) {
            previous.complete();
        }

        sendTo(emitter, currentStatus);
        if (isTerminal(currentStatus)) {
            emitter.complete();
        }
        return emitter;
    }

    public void publish(Long ficheId, StatutGenerationPdf status) {
        SseEmitter emitter = emitters.get(ficheId);
        if (emitter == null) {
            return;
        }
        sendTo(emitter, status);
        if (isTerminal(status)) {
            emitter.complete();
        }
    }

    private boolean isTerminal(StatutGenerationPdf status) {
        return status == StatutGenerationPdf.TERMINEE || status == StatutGenerationPdf.ECHEC;
    }

    private void sendTo(SseEmitter emitter, StatutGenerationPdf status) {
        try {
            emitter.send(SseEmitter.event()
                    .reconnectTime(reconnectDelayMs)
                    .name("generation")
                    .data(status.name()));
        } catch (IOException | IllegalStateException exception) {
            log.debug("Connexion SSE de génération fermée : {}", exception.getMessage());
            emitter.complete();
        }
    }

    private void remove(Long ficheId, SseEmitter emitter) {
        synchronized (this) {
            emitters.remove(ficheId, emitter);
        }
    }
}
