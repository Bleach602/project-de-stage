package IFFPO_Web_Platform.service.implementation;

import org.apache.tika.Tika;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.Set;

@Service
public class FileValidationService {

    @Value("${app.upload.max-file-size:3MB}")
    private DataSize maxFileSize;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("png", "jpg", "jpeg");
    private static final Set<String> ALLOWED_MIME_TYPES = Set.of(
            "image/png",
            "image/jpeg",
            "image/jpg"

    );

    private final Tika tika = new Tika();

    public MultipartFile validateImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Le fichier image est obligatoire.");
        }
        if (file.getSize() > maxFileSize.toBytes()) {
            throw new IllegalArgumentException("Le fichier dépasse la taille maximale autorisée de "
                    + maxFileSize.toMegabytes() + " Mo.");
        }

        String filename = file.getOriginalFilename();
        if (filename == null || filename.isBlank() || !hasAllowedExtension(filename)) {
            throw new IllegalArgumentException(
                    "Extension de fichier non autorisée. Formats acceptés : .png, .jpg et .jpeg."
            );
        }

        try (InputStream inputStream = file.getInputStream()) {
            String detectedMimeType = tika.detect(inputStream, filename);
            if (!ALLOWED_MIME_TYPES.contains(detectedMimeType)) {
                throw new IllegalArgumentException(
                        "Le contenu réel du fichier ne correspond pas à une image PNG ou JPEG valide."
                );
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Impossible de lire le fichier image.", exception);
        }
        return file;
    }

    private boolean hasAllowedExtension(String filename) {
        int lastDot = filename.lastIndexOf('.');
        if (lastDot < 0 || lastDot == filename.length() - 1) {
            return false;
        }
        String extension = filename.substring(lastDot + 1).toLowerCase(Locale.ROOT);
        return ALLOWED_EXTENSIONS.contains(extension);
    }
}
