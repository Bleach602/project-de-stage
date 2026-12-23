package IFFPO_Web_Platform.storage;

import java.time.Duration;

/**
 * Contrat unique de stockage des fichiers, indépendant du fournisseur.
 * Les clés sont relatives à la racine du stockage et restent stables.
 */
public interface StorageService {
    String store(byte[] content, String key, String contentType);
    byte[] read(String key);
    void delete(String key);
    String publicUrl(String key);
    String presignedUrl(String key, Duration validity);

    default String presignedUrl(String key, Duration validity, String responseContentDisposition) {
        return presignedUrl(key, validity);
    }
}
