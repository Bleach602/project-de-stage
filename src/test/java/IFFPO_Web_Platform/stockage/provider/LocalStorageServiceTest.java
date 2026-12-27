package IFFPO_Web_Platform.stockage.provider;

import IFFPO_Web_Platform.stockage.provider.LocalStorageService;
import IFFPO_Web_Platform.stockage.config.properties.StorageProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class FileStorageServiceTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void shouldStoreAndReadFileFromLocalStorage() {
        StorageProperties properties = new StorageProperties();
        properties.setLocalPath(temporaryDirectory.toString());
        LocalStorageService storage = new LocalStorageService(properties);
        byte[] content = "contenu de test".getBytes();

        String key = storage.store(content, "documents/test/fichier.txt", "text/plain");

        assertArrayEquals(content, storage.read(key));
    }

    @Test
    void shouldRejectPathTraversal() {
        StorageProperties properties = new StorageProperties();
        properties.setLocalPath(temporaryDirectory.toString());
        LocalStorageService storage = new LocalStorageService(properties);

        assertThrows(IllegalArgumentException.class,
                () -> storage.store(new byte[]{1}, "../hors-stockage.txt", "application/octet-stream"));
    }
}
