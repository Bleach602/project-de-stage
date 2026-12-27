package IFFPO_Web_Platform.document.service;

import IFFPO_Web_Platform.document.dto.DocumentDTO;
import IFFPO_Web_Platform.actualite.domain.Actualites;
import IFFPO_Web_Platform.common.validation.FileValidationService;
import IFFPO_Web_Platform.candidature.domain.Candidature;
import IFFPO_Web_Platform.document.domain.Document;
import IFFPO_Web_Platform.document.domain.TypeDocument;
import IFFPO_Web_Platform.formation.domain.Formateur;
import IFFPO_Web_Platform.notification.domain.TypeNotification;
import IFFPO_Web_Platform.utilisateur.domain.Utilisateur;
import IFFPO_Web_Platform.candidature.domain.StatutCandidature;

import IFFPO_Web_Platform.actualite.repository.ActualiteRepository;
import IFFPO_Web_Platform.candidature.repository.CandidatureRepository;
import IFFPO_Web_Platform.document.repository.DocumentRepository;
import IFFPO_Web_Platform.formation.repository.FormateurRepository;
import IFFPO_Web_Platform.utilisateur.repository.UtilisateurRepository;

import IFFPO_Web_Platform.notification.service.NotificationService;

import IFFPO_Web_Platform.stockage.provider.StorageService;
import IFFPO_Web_Platform.stockage.config.properties.StorageProperties;
import IFFPO_Web_Platform.stockage.provider.LocalStorageAccess;
import IFFPO_Web_Platform.stockage.service.impl.ImageOptimizationService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.multipart.MultipartFile;
import org.apache.tika.Tika;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.net.URI;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DocumentServiceImpl implements DocumentService {
    private final UtilisateurRepository utilisateurRepository;
    private final CandidatureRepository candidatureRepository;
    private final DocumentRepository documentRepository;
    private final ActualiteRepository actualiteRepository;
    private final FormateurRepository formateurRepository;
    private final StorageService storageService;
    private final FileValidationService fileValidationService;
    private final StorageProperties storageProperties;
    private final LocalStorageAccess localStorageAccess;
    private final NotificationService notificationService;
    private final ImageOptimizationService imageOptimizationService;

    public Resource telecharger(Long documentId) {
        Document document = findDocument(documentId);
        return new ByteArrayResource(readStored(document));
    }

    @Override
    @Transactional
    public void remplacerDocument(Long documentId, MultipartFile nouveauFichier, String email) throws IOException {
        if (nouveauFichier == null || nouveauFichier.isEmpty())
            throw new IllegalArgumentException("Aucun nouveau fichier sélectionné.");

        Document document = findDocument(documentId);
        Candidature candidature = document.getCandidature();
        if (candidature == null || candidature.getUtilisateur() == null
                || !candidature.getUtilisateur().getEmail().equalsIgnoreCase(email)) {
            throw new AccessDeniedException("Vous ne pouvez pas modifier ce document.");
        }

        nouveauFichier = fileValidationService.validateImage(nouveauFichier);
        StatutCandidature statut = candidature.getStatutCandidature();
        if (statut != StatutCandidature.EN_ATTENTE && statut != StatutCandidature.EN_COURS_DE_CORRECTION)
            throw new IllegalStateException("Votre dossier est déjà traité. Les documents ne peuvent plus être modifiés.");

        TypeDocument type = document.getTypeDocument();
        boolean concerne = candidature.getDocumentsACorriger().contains(type);
        if (statut == StatutCandidature.EN_COURS_DE_CORRECTION && !concerne)
            throw new IllegalStateException("Ce document n'est pas concerné par la correction demandée.");
        if (statut == StatutCandidature.EN_COURS_DE_CORRECTION && !candidature.peutEncoreCorriger())
            throw new IllegalStateException("Limite de corrections atteinte. Contactez l'administration.");

        String oldKey = document.getStorageKey();
        String oldProvider = document.getStorageProvider();
        StoredUpload upload = storeUpload(nouveauFichier, type);
        String newKey = upload.key();
        String contentType = upload.contentType();

        document.setNomFichier(nouveauFichier.getOriginalFilename());
        document.setStorageKey(newKey);
        document.setStorageProvider(storageProperties.getProvider());
        document.setContentType(contentType);
        documentRepository.save(document);

        if (oldKey != null && !oldKey.equals(newKey)) {
            try { deleteStored(oldKey, oldProvider); } catch (RuntimeException ignored) { /* nettoyage différé possible */ }
        }

        if (statut == StatutCandidature.EN_COURS_DE_CORRECTION && concerne) {
            candidature.getDocumentsACorriger().remove(type);
            if (candidature.getDocumentsACorriger().isEmpty()) {
                candidature.setNombreTentativesCorrection(candidature.getNombreTentativesCorrection() + 1);
                candidature.setStatutCandidature(StatutCandidature.EN_ATTENTE);
                candidature.setMessageCorrection(null);
            }
            candidatureRepository.save(candidature);
            notificationService.creerPourUtilisateur(candidature.getUtilisateur().getEmail(), "Correction enregistrée", "Votre document " + type.name() + " a bien été corrigé et renvoyé.", TypeNotification.SUCCESS, "fa-check-circle", "/candidat/dashboard");
            notificationService.notifierPermission("PERM_GESTION_CANDIDATURE", "Correction reçue",
                    candidature.getUtilisateur().getPrenom() + " " + candidature.getUtilisateur().getNom()
                            + " a renvoyé les documents corrigés pour sa candidature.",
                    TypeNotification.SUCCESS, "bx-check-circle", "/dashboard/candidatures/" + candidature.getId());
        }
    }

    @Override
    @Transactional
    public ResponseEntity<Resource> voirDocumentCandidat(Long documentId, String email) {
        Document document = findDocument(documentId);
        Candidature candidature = document.getCandidature();
        if (candidature == null || candidature.getUtilisateur() == null
                || !candidature.getUtilisateur().getEmail().equalsIgnoreCase(email)) {
            throw new AccessDeniedException("Vous ne pouvez pas consulter ce document.");
        }
        return construireReponseDocument(document);
    }

    @Override
    public ResponseEntity<Resource> voirDocument(Long documentId) {
        return construireReponseDocument(findDocument(documentId));
    }

    private ResponseEntity<Resource> construireReponseDocument(Document document) {
        String key = requireKey(document);

        // Le contrôleur appelant applique d'abord son contrôle d'autorisation métier.
        String provider = providerFor(document);
        if ("B2".equalsIgnoreCase(provider)) {
            URI signedUri = URI.create(storageService.presignedUrl(key, Duration.ofMinutes(5)));
            return ResponseEntity.status(302).location(signedUri).build();
        }

        byte[] bytes = "LOCAL".equalsIgnoreCase(provider)
                ? localStorageAccess.read(key)
                : storageService.read(key);
        MediaType mediaType = document.getContentType() != null
                ? MediaType.parseMediaType(document.getContentType())
                : determinerMediaType(document.getNomFichier());
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + safeFilename(document.getNomFichier()) + "\"")
                .contentLength(bytes.length)
                .body(new ByteArrayResource(bytes));
    }

    @Override
    @Transactional
    public Document remplacerPhotoFormateur_and_Actualite(Long formateurId, MultipartFile nouveauFichier) throws IOException {
        if (nouveauFichier == null || nouveauFichier.isEmpty())
            throw new IllegalArgumentException("Aucun nouveau fichier sélectionné.");
        nouveauFichier = fileValidationService.validateImage(nouveauFichier);
        Formateur formateur = formateurRepository.findById(formateurId)
                .orElseThrow(() -> new IllegalArgumentException("Formateur introuvable : " + formateurId));
        if (formateur.getPhoto() == null) throw new IllegalStateException("Le formateur n'a pas de photo à remplacer.");
        Document document = findDocument(formateur.getPhoto().getId());
        replaceStoredFile(document, nouveauFichier);
        document.setFormateur(formateur);
        return document;
    }

    @Override
    @Transactional
    public Document remplacerPhoto_Actualite(Long actualiteId, MultipartFile nouveauFichier) throws IOException {
        if (nouveauFichier == null || nouveauFichier.isEmpty())
            throw new IllegalArgumentException("Aucun nouveau fichier sélectionné.");
        nouveauFichier = fileValidationService.validateImage(nouveauFichier);
        Actualites actualites = actualiteRepository.findById(actualiteId)
                .orElseThrow(() -> new IllegalArgumentException("Actualité introuvable : " + actualiteId));
        if (actualites.getPhoto() == null) throw new IllegalStateException("L'actualité n'a pas de photo à remplacer.");
        Document document = findDocument(actualites.getPhoto().getId());
        replaceStoredFile(document, nouveauFichier);
        document.setActualites(actualites);
        return document;
    }

    private void replaceStoredFile(Document document, MultipartFile file) throws IOException {
        String oldKey = document.getStorageKey();
        String oldProvider = document.getStorageProvider();
        StoredUpload upload = storeUpload(file, document.getTypeDocument());
        String newKey = upload.key();
        String mime = upload.contentType();
        document.setNomFichier(file.getOriginalFilename());
        document.setStorageKey(newKey);
        document.setStorageProvider(storageProperties.getProvider());
        document.setContentType(mime);
        documentRepository.save(document);
        if (oldKey != null && !oldKey.equals(newKey)) {
            try { deleteStored(oldKey, oldProvider); } catch (RuntimeException ignored) { }
        }
    }

    @Override
    @Transactional
    public List<DocumentDTO> getDocuments(String email) {
        Utilisateur utilisateur = utilisateurRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Utilisateur introuvable."));
        Optional<Candidature> candidatureOpt =
                candidatureRepository.findFirstByUtilisateurOrderByDateCandidatureDesc(utilisateur);
        if (candidatureOpt.isEmpty()) return Collections.emptyList();

        Candidature candidature = candidatureOpt.get();
        var aCorriger = candidature.getDocumentsACorriger() != null
                ? candidature.getDocumentsACorriger() : Collections.<TypeDocument>emptySet();

        return documentRepository.findByCandidature(candidature).stream().map(document -> {
            DocumentDTO dto = new DocumentDTO();
            dto.setId(document.getId());
            dto.setNomFichier(document.getNomFichier());
            dto.setTypeDocument(document.getTypeDocument());
            dto.setDateModification(document.getDateModification());
            dto.setACorriger(aCorriger.contains(document.getTypeDocument()));
            return dto;
        }).toList();
    }

    private Document findDocument(Long id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Document introuvable."));
    }


    private String providerFor(Document document) {
        return document.getStorageProvider() == null || document.getStorageProvider().isBlank()
                ? storageProperties.getProvider() : document.getStorageProvider();
    }

    private byte[] readStored(Document document) {
        String key = requireKey(document);
        return "LOCAL".equalsIgnoreCase(providerFor(document))
                ? localStorageAccess.read(key) : storageService.read(key);
    }

    private void deleteStored(String key, String provider) {
        if ("LOCAL".equalsIgnoreCase(provider)) localStorageAccess.delete(key);
        else storageService.delete(key);
    }

    private String requireKey(Document document) {
        if (document.getStorageKey() == null || document.getStorageKey().isBlank())
            throw new IllegalStateException("Ce document ne possède pas de clé de stockage.");
        return document.getStorageKey();
    }

    private String buildKey(TypeDocument type, String filename) {
        String folder = switch (type) {
            case ACTUALITE -> "photos/actualites";
            case PHOTO_FORMATEUR -> "photos/formateurs";
            case PHOTO_IDENTITE -> "documents/identite";
            case RECU_PAIEMENT -> "documents/recus";
            case FICHE_INSCRIPTION -> "documents/fiches-inscription";
            default -> "documents/" + type.name().toLowerCase(Locale.ROOT);
        };
        String ext = "";
        if (filename != null && filename.lastIndexOf('.') >= 0) {
            String candidate = filename.substring(filename.lastIndexOf('.')).toLowerCase(Locale.ROOT);
            if (candidate.matches("\\.[a-z0-9]{1,10}")) ext = candidate;
        }
        return folder + "/" + UUID.randomUUID() + ext;
    }

    private StoredUpload storeUpload(MultipartFile file, TypeDocument type) throws IOException {
        if (file.getSize() > 3L * 1024 * 1024) {
            throw new IllegalArgumentException("Chaque fichier ne doit pas dépasser 3 Mo.");
        }
        Path temporary = Files.createTempFile("iffpo-replacement-", ".tmp");
        try {
            try (InputStream input = file.getInputStream()) {
                Files.copy(input, temporary, StandardCopyOption.REPLACE_EXISTING);
            }
            String mime;
            try (InputStream input = Files.newInputStream(temporary)) {
                mime = new Tika().detect(input, file.getOriginalFilename());
            }
            Path storedFile = temporary;
            String extension = extensionOf(file.getOriginalFilename());
            ImageOptimizationService.OptimizedImage optimized = null;
            if (type == TypeDocument.ACTUALITE || type == TypeDocument.PHOTO_FORMATEUR) {
                optimized = imageOptimizationService.optimize(temporary);
                storedFile = optimized.path();
                mime = optimized.contentType();
                extension = optimized.extension();
            }
            String key = buildKey(type, "upload" + extension);
            try {
                storageService.store(storedFile, key, mime);
            } finally {
                if (optimized != null) optimized.close();
            }
            return new StoredUpload(key, mime);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private String extensionOf(String filename) {
        if (filename == null || filename.lastIndexOf('.') < 0) return "";
        String extension = filename.substring(filename.lastIndexOf('.')).toLowerCase(Locale.ROOT);
        return extension.matches("\\.[a-z0-9]{1,10}") ? extension : "";
    }

    private record StoredUpload(String key, String contentType) {}

    private String safeFilename(String filename) {
        return filename == null ? "document" : filename.replaceAll("[\\r\\n\\\"\\\\]", "_");
    }

    private MediaType determinerMediaType(String filename) {
        if (filename == null) return MediaType.APPLICATION_OCTET_STREAM;
        String name = filename.toLowerCase(Locale.ROOT);
        if (name.endsWith(".pdf")) return MediaType.APPLICATION_PDF;
        if (name.endsWith(".jpg") || name.endsWith(".jpeg")) return MediaType.IMAGE_JPEG;
        if (name.endsWith(".png")) return MediaType.IMAGE_PNG;
        if (name.endsWith(".gif")) return MediaType.IMAGE_GIF;
        return MediaType.APPLICATION_OCTET_STREAM;
    }
}
