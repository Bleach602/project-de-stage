package IFFPO_Web_Platform.stockage.provider;

import java.time.Duration;
import java.nio.file.Path;

/**
 * Contrat unique de stockage des fichiers, indépendant du fournisseur.
 * Les clés sont relatives à la racine du stockage et restent stables.
 */
public interface StorageService {
    String store(byte[] content, String key, String contentType);
    String store(Path content, String key, String contentType);
    byte[] read(String key);
    void delete(String key);
    String publicUrl(String key);
    String presignedUrl(String key, Duration validity);

    default String presignedUrl(String key, Duration validity, String responseContentDisposition) {
        return presignedUrl(key, validity);
    }
}
