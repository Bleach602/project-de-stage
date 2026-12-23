package IFFPO_Web_Platform.controller;

import IFFPO_Web_Platform.entity.Document;
import IFFPO_Web_Platform.repository.DocumentRepository;
import IFFPO_Web_Platform.storage.StorageProperties;
import IFFPO_Web_Platform.storage.LocalStorageAccess;
import IFFPO_Web_Platform.storage.StorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.time.Duration;

@RestController
@RequestMapping("/fichiers")
@RequiredArgsConstructor
public class PublicStorageController {
    private final DocumentRepository documentRepository;
    private final StorageService storageService;
    private final StorageProperties storageProperties;
    private final LocalStorageAccess localStorageAccess;

    @GetMapping("/public/**")
    public ResponseEntity<byte[]> afficherImagePublique(HttpServletRequest request) {
        String prefix = request.getContextPath() + "/fichiers/public/";
        String uri = request.getRequestURI();
        if (!uri.startsWith(prefix)) return ResponseEntity.notFound().build();

        String key = uri.substring(prefix.length());
        Document document = documentRepository.findByStorageKey(key).orElse(null);
        if (document == null || !document.isPublic()) return ResponseEntity.notFound().build();
        if (document.getTypeDocument() == null
                || !(document.getTypeDocument().name().equals("ACTUALITE")
                || document.getTypeDocument().name().equals("PHOTO_FORMATEUR"))) {
            return ResponseEntity.notFound().build();
        }

        MediaType mediaType = document.getContentType() == null
                ? MediaType.APPLICATION_OCTET_STREAM
                : MediaType.parseMediaType(document.getContentType());
        if (!MediaType.IMAGE_PNG.equals(mediaType) && !MediaType.IMAGE_JPEG.equals(mediaType)) {
            return ResponseEntity.notFound().build();
        }

        // Les fichiers publics B2 sont servis directement par le CDN/endpoint B2 :
        // le serveur Spring ne retransfère pas les octets et ne consomme pas son egress.
        String provider = document.getStorageProvider() == null
                ? storageProperties.getProvider() : document.getStorageProvider();
        if ("B2".equalsIgnoreCase(provider)) {
            return ResponseEntity.status(302)
                    .location(URI.create(storageService.publicUrl(key)))
                    .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePublic())
                    .build();
        }

        byte[] bytes = "LOCAL".equalsIgnoreCase(provider)
                ? localStorageAccess.read(key)
                : storageService.read(key);
        return ResponseEntity.ok()
                .contentType(mediaType)
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePublic())
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                .header("X-Content-Type-Options", "nosniff")
                .body(bytes);
    }
}
