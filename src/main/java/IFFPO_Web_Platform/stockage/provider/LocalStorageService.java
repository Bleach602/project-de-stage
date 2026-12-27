package IFFPO_Web_Platform.stockage.provider;

import IFFPO_Web_Platform.stockage.config.properties.StorageProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.UUID;

@Service
@ConditionalOnExpression("'${storage.provider:}'.equalsIgnoreCase('LOCAL')")
public class LocalStorageService implements StorageService {
    private final Path root;

    public LocalStorageService(StorageProperties properties) {
        String configured = properties.getLocalPath();
        this.root = (configured == null || configured.isBlank())
                ? Path.of(System.getProperty("user.home"), ".iffpo", "storage").toAbsolutePath().normalize()
                : Path.of(configured).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new IllegalStateException("Impossible d'initialiser le stockage local.", e);
        }
    }

    @Override
    public String store(byte[] content, String key, String contentType) {
        if (content == null) throw new IllegalArgumentException("Le contenu du fichier est obligatoire.");
        Path target = resolve(key);
        try {
            Files.createDirectories(target.getParent());
            Path temporary = target.resolveSibling(target.getFileName() + "." + UUID.randomUUID() + ".tmp");
            Files.write(temporary, content);
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException unsupportedAtomicMove) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return normalizeKey(key);
        } catch (IOException e) {
            throw new IllegalStateException("Impossible d'enregistrer le fichier local.", e);
        }
    }

    @Override
    public String store(Path content, String key, String contentType) {
        if (content == null || !Files.isRegularFile(content))
            throw new IllegalArgumentException("Le fichier à stocker est introuvable.");
        Path target = resolve(key);
        try {
            Files.createDirectories(target.getParent());
            Path temporary = target.resolveSibling(target.getFileName() + "." + UUID.randomUUID() + ".tmp");
            Files.copy(content, temporary, StandardCopyOption.REPLACE_EXISTING);
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException unsupportedAtomicMove) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return normalizeKey(key);
        } catch (IOException e) {
            throw new IllegalStateException("Impossible d'enregistrer le fichier local.", e);
        }
    }


    public InputStream openRead(String key) throws IOException {
        return Files.newInputStream(resolve(key));
    }

    public long size(String key) throws IOException {
        return Files.size(resolve(key));
    }

    public byte[] read(String key) {
        try { return Files.readAllBytes(resolve(key)); }
        catch (IOException e) { throw new IllegalStateException("Fichier introuvable ou illisible.", e); }
    }

    @Override
    public void delete(String key) {
        try { Files.deleteIfExists(resolve(key)); }
        catch (IOException e) { throw new IllegalStateException("Impossible de supprimer le fichier.", e); }
    }

    @Override
    public String publicUrl(String key) {
        return "/fichiers/public/" + normalizeKey(key);
    }

    @Override
    public String presignedUrl(String key, Duration validity) {
        return "/fichiers/prive/" + normalizeKey(key);
    }

    private Path resolve(String key) {
        String normalized = normalizeKey(key);
        Path result = root.resolve(normalized).normalize();
        if (!result.startsWith(root)) throw new IllegalArgumentException("Clé de stockage invalide.");
        return result;
    }

    private String normalizeKey(String key) {
        if (key == null || key.isBlank() || key.startsWith("/") || key.contains("\\") || key.contains(".."))
            throw new IllegalArgumentException("Clé de stockage invalide.");
        return key;
    }
}
