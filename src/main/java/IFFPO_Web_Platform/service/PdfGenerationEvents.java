package IFFPO_Web_Platform.service;

import IFFPO_Web_Platform.entity.enums.StatutGenerationPdf;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Diffusion SSE des changements d'état uniquement.
 * Aucun polling ni accès base de données depuis ce composant.
 */
@Slf4j
@Component
public class PdfGenerationEvents {

    private final ConcurrentHashMap<Long, Set<SseEmitter>> emitters = new ConcurrentHashMap<>();

    public SseEmitter subscribe(Long ficheId, StatutGenerationPdf currentStatus) {
        SseEmitter emitter = new SseEmitter(5 * 60 * 1000L);
        emitters.computeIfAbsent(ficheId, ignored -> ConcurrentHashMap.newKeySet()).add(emitter);

        emitter.onCompletion(() -> remove(ficheId, emitter));
        emitter.onTimeout(() -> {
            remove(ficheId, emitter);
            emitter.complete();
        });
        emitter.onError(error -> remove(ficheId, emitter));

        // L'état courant est envoyé une seule fois à l'ouverture du flux.
        sendTo(emitter, currentStatus);
        return emitter;
    }

    public void publish(Long ficheId, StatutGenerationPdf status) {
        Set<SseEmitter> subscribers = emitters.get(ficheId);
        if (subscribers == null || subscribers.isEmpty()) {
            return;
        }
        subscribers.forEach(emitter -> sendTo(emitter, status));
        if (status == StatutGenerationPdf.TERMINEE || status == StatutGenerationPdf.ECHEC) {
            subscribers.forEach(SseEmitter::complete);
        }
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
        Set<SseEmitter> subscribers = emitters.get(ficheId);
        if (subscribers != null) {
            subscribers.remove(emitter);
            if (subscribers.isEmpty()) {
                emitters.remove(ficheId, subscribers);
            }
        }
    }
}
