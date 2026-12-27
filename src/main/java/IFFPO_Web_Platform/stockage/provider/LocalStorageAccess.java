package IFFPO_Web_Platform.stockage.provider;

import IFFPO_Web_Platform.stockage.config.properties.StorageProperties;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Accès en lecture/suppression aux anciens objets locaux.
 * Ne participe jamais au choix du fournisseur utilisé pour les nouveaux dépôts.
 */
@Component
public class LocalStorageAccess {
    private final Path root;

    public LocalStorageAccess(StorageProperties properties) {
        String configured = properties.getLocalPath();
        this.root = (configured == null || configured.isBlank())
                ? Path.of(System.getProperty("user.home"), ".iffpo", "storage").toAbsolutePath().normalize()
                : Path.of(configured).toAbsolutePath().normalize();
    }

    public InputStream openRead(String key) throws IOException {
        return Files.newInputStream(resolve(key));
    }

    public long size(String key) throws IOException {
        return Files.size(resolve(key));
    }

    public byte[] read(String key) {
        try {
            return Files.readAllBytes(resolve(key));
        } catch (IOException e) {
            throw new IllegalStateException("Fichier local introuvable ou illisible.", e);
        }
    }

    public void delete(String key) {
        try {
            Files.deleteIfExists(resolve(key));
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de supprimer l'ancien fichier local.", e);
        }
    }

    private Path resolve(String key) {
        if (key == null || key.isBlank() || key.startsWith("/") || key.contains("\\") || key.contains("..")) {
            throw new IllegalArgumentException("Clé de stockage local invalide.");
        }
        Path target = root.resolve(key).normalize();
        if (!target.startsWith(root)) throw new IllegalArgumentException("Clé de stockage local invalide.");
        return target;
    }
}
