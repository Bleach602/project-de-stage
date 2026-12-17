package IFFPO_Web_Platform.service;

import IFFPO_Web_Platform.entity.enums.StatutGenerationPdf;
import lombok.extern.slf4j.Slf4j;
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

    private static final int MAX_CONNECTIONS = 50;
    private final ConcurrentHashMap<Long, SseEmitter> emitters = new ConcurrentHashMap<>();

    public SseEmitter subscribe(Long ficheId, StatutGenerationPdf currentStatus) {
        if (!emitters.containsKey(ficheId) && emitters.size() >= MAX_CONNECTIONS) {
            throw new IllegalStateException("Capacité maximale de suivi atteinte.");
        }

        SseEmitter emitter = new SseEmitter(5 * 60 * 1000L);
        SseEmitter previous = emitters.put(ficheId, emitter);
        if (previous != null) {
            previous.complete();
        }

        emitter.onCompletion(() -> remove(ficheId, emitter));
        emitter.onTimeout(() -> {
            remove(ficheId, emitter);
            emitter.complete();
        });
        emitter.onError(error -> remove(ficheId, emitter));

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
            emitter.send(SseEmitter.event().name("generation").data(status.name()));
        } catch (IOException | IllegalStateException exception) {
            log.debug("Connexion SSE de génération fermée : {}", exception.getMessage());
            emitter.complete();
        }
    }

    private void remove(Long ficheId, SseEmitter emitter) {
        emitters.remove(ficheId, emitter);
    }
}
