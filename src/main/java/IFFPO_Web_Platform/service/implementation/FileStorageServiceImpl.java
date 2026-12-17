package IFFPO_Web_Platform.service.implementation;

import IFFPO_Web_Platform.entity.Document;
import IFFPO_Web_Platform.entity.enums.TypeDocument;
import IFFPO_Web_Platform.repository.DocumentRepository;
import IFFPO_Web_Platform.service.FileStorageService;
import IFFPO_Web_Platform.storage.StorageService;
import IFFPO_Web_Platform.storage.StorageProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.apache.tika.Tika;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FileStorageServiceImpl implements FileStorageService {
    private final DocumentRepository documentRepository;
    private final StorageService storageService;
    private final StorageProperties storageProperties;

    @Override
    public Document savePhoto(MultipartFile file) {
        return saveDocument(file, TypeDocument.PHOTO_IDENTITE, "photos/identite");
    }

    @Override
    public Document saveDocument(MultipartFile file, TypeDocument typeDocument, String dossier) {
        if (file == null || file.isEmpty()) return null;
        if (typeDocument == null) throw new IllegalArgumentException("Le type du document est obligatoire.");

        try {
            String folder = folderFor(typeDocument, dossier);
            String extension = extension(file.getOriginalFilename());
            String key = folder + "/" + UUID.randomUUID() + extension;
            byte[] content = file.getBytes();
            String contentType = new Tika().detect(content, file.getOriginalFilename());
            storageService.store(content, key, contentType);

            Document document = new Document();
            document.setTypeDocument(typeDocument);
            document.setNomFichier(file.getOriginalFilename());
            document.setStorageKey(key);
            document.setStorageProvider(storageProvider());
            document.setContentType(contentType);
            document.setPublic(typeDocument == TypeDocument.ACTUALITE || typeDocument == TypeDocument.PHOTO_FORMATEUR);
            return documentRepository.save(document);
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de lire le fichier envoyé.", e);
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
