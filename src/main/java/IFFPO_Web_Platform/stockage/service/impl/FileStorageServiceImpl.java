package IFFPO_Web_Platform.stockage.service.impl;

import IFFPO_Web_Platform.document.domain.Document;
import IFFPO_Web_Platform.document.domain.TypeDocument;
import IFFPO_Web_Platform.document.repository.DocumentRepository;
import IFFPO_Web_Platform.stockage.service.FileStorageService;
import IFFPO_Web_Platform.stockage.provider.StorageService;
import IFFPO_Web_Platform.stockage.config.properties.StorageProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.apache.tika.Tika;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class FileStorageServiceImpl implements FileStorageService {
    private final DocumentRepository documentRepository;
    private final StorageService storageService;
    private final StorageProperties storageProperties;
    private final ImageOptimizationService imageOptimizationService;
    private static final long MAX_FILE_SIZE_BYTES = 3L * 1024 * 1024;

    @Override
    public Document savePhoto(MultipartFile file) {
        return saveDocument(file, TypeDocument.PHOTO_IDENTITE, "photos/identite");
    }

    @Override
    public Document saveDocument(MultipartFile file, TypeDocument typeDocument, String dossier) {
        return saveDocumentInternal(file, typeDocument, dossier, key -> {});
    }

    @Override
    public List<Document> saveDocuments(List<MultipartFile> files, List<TypeDocument> types, List<String> dossiers) {
        if (files == null || types == null || dossiers == null || files.isEmpty()
                || files.size() != types.size() || files.size() != dossiers.size()) {
            throw new IllegalArgumentException("Les fichiers et leurs informations doivent être fournis en nombre identique.");
        }
        List<String> uploadedKeys = new ArrayList<>();
        List<Document> documents = new ArrayList<>();
        try {
            for (int i = 0; i < files.size(); i++) {
                if (files.get(i) == null || files.get(i).isEmpty() || types.get(i) == null) {
                    throw new IllegalArgumentException("Chaque document du dossier doit être renseigné.");
                }
                documents.add(saveDocumentInternal(files.get(i), types.get(i), dossiers.get(i), uploadedKeys::add));
            }
            return List.copyOf(documents);
        } catch (RuntimeException originalError) {
            for (int i = uploadedKeys.size() - 1; i >= 0; i--) {
                String key = uploadedKeys.get(i);
                try {
                    storageService.delete(key);
                } catch (RuntimeException cleanupError) {
                    log.error("Échec du nettoyage du fichier après un dépôt incomplet : {}", key, cleanupError);
                    originalError.addSuppressed(cleanupError);
                }
            }
            throw originalError;
        }
    }

    private Document saveDocumentInternal(MultipartFile file, TypeDocument typeDocument, String dossier, Consumer<String> onStored) {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("Le fichier est obligatoire.");
        if (typeDocument == null) throw new IllegalArgumentException("Le type du document est obligatoire.");
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new IllegalArgumentException("Chaque fichier ne doit pas dépasser 3 Mo.");
        }
        Path temporary = null;
        try {
            String folder = folderFor(typeDocument, dossier);
            temporary = Files.createTempFile("iffpo-upload-", ".tmp");
            try (InputStream input = file.getInputStream()) {
                Files.copy(input, temporary, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
            String contentType;
            try (InputStream input = Files.newInputStream(temporary)) {
                contentType = new Tika().detect(input, file.getOriginalFilename());
            }
            String extension = extension(file.getOriginalFilename());
            Path storedFile = temporary;
            ImageOptimizationService.OptimizedImage optimized = null;
            if (typeDocument == TypeDocument.ACTUALITE || typeDocument == TypeDocument.PHOTO_FORMATEUR) {
                optimized = imageOptimizationService.optimize(temporary);
                storedFile = optimized.path();
                contentType = optimized.contentType();
                extension = optimized.extension();
            }
            String key = folder + "/" + UUID.randomUUID() + extension;
            try {
                storageService.store(storedFile, key, contentType);
            } finally {
                if (optimized != null) optimized.close();
            }
            onStored.accept(key);
            Document document = new Document();
            document.setTypeDocument(typeDocument);
            document.setNomFichier(file.getOriginalFilename());
            document.setStorageKey(key);
            document.setStorageProvider(storageProvider());
            document.setContentType(contentType);
            document.setPublic(typeDocument == TypeDocument.ACTUALITE || typeDocument == TypeDocument.PHOTO_FORMATEUR);
            return documentRepository.save(document);
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de lire ou d’optimiser le fichier envoyé.", e);
        } finally {
            if (temporary != null) {
                try { Files.deleteIfExists(temporary); }
                catch (IOException e) { log.warn("Impossible de supprimer le fichier temporaire {}", temporary, e); }
            }
        }
    }

    @Override
    public void deleteFile(Document document) {
        if (document == null || document.getStorageKey() == null || document.getStorageKey().isBlank()) return;
        storageService.delete(document.getStorageKey());
    }

    private String folderFor(TypeDocument type, String dossier) {
        return switch (type) {
            case ACTUALITE -> "photos/actualites";
            case PHOTO_FORMATEUR -> "photos/formateurs";
            case PHOTO_IDENTITE -> "documents/identite";
            case RECU_PAIEMENT -> "documents/recus";
            case FICHE_INSCRIPTION -> "documents/fiches-inscription";
            default -> "documents/" + type.name().toLowerCase(Locale.ROOT);
        };
    }

    private String storageProvider() {
        return storageProperties.getProvider();
    }

    private String extension(String filename) {
        if (filename == null) return "";
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) return "";
        String ext = filename.substring(dot).toLowerCase(Locale.ROOT);
        return ext.matches("\\.[a-z0-9]{1,10}") ? ext : "";
    }
}
