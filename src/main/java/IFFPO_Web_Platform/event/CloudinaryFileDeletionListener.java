package IFFPO_Web_Platform.event;

import IFFPO_Web_Platform.service.Cloudinary.CloudinaryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Nettoie les anciens fichiers uniquement après validation de la transaction.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CloudinaryFileDeletionListener {

    private final CloudinaryService cloudinaryService;

    @Async("cloudinaryTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void supprimerAncienFichier(CloudinaryFileDeletionEvent event) {
        try {
            cloudinaryService.deleteFile(
                    event.publicId(),
                    event.resourceType()
            );

            log.info(
                    "Ancien fichier Cloudinary supprimé : {}",
                    event.publicId()
            );
        } catch (Exception exception) {
            // Le remplacement du document est déjà validé en base.
            // Une erreur de nettoyage ne doit pas annuler cette opération.
            log.error(
                    "Échec de suppression de l'ancien fichier Cloudinary : {}",
                    event.publicId(),
                    exception
            );
        }
    }
}
