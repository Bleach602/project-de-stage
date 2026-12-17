package IFFPO_Web_Platform.event;

/**
 * Demande la suppression d'un ancien fichier Cloudinary.
 */
public record CloudinaryFileDeletionEvent(
        String publicId,
        String resourceType
) {
}
