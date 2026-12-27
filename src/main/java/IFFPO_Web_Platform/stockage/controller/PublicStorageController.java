package IFFPO_Web_Platform.stockage.controller;

import IFFPO_Web_Platform.document.domain.Document;
import IFFPO_Web_Platform.document.repository.DocumentRepository;
import IFFPO_Web_Platform.stockage.config.properties.StorageProperties;
import IFFPO_Web_Platform.stockage.provider.LocalStorageAccess;
import IFFPO_Web_Platform.stockage.provider.StorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.io.IOException;
import java.io.InputStream;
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
    public ResponseEntity<?> afficherImagePublique(HttpServletRequest request) {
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

        if ("LOCAL".equalsIgnoreCase(provider)) {
            try {
                long size = localStorageAccess.size(key);
                StreamingResponseBody body = output -> {
                    try (InputStream input = localStorageAccess.openRead(key)) { input.transferTo(output); }
                };
                return ResponseEntity.ok().contentType(mediaType).contentLength(size)
                        .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePublic())
                        .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                        .header("X-Content-Type-Options", "nosniff").body(body);
            } catch (IOException e) { return ResponseEntity.notFound().build(); }
        }
        byte[] bytes = storageService.read(key);
        return ResponseEntity.ok()
                .contentType(mediaType)
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePublic())
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                .header("X-Content-Type-Options", "nosniff")
                .body(bytes);
    }
}
