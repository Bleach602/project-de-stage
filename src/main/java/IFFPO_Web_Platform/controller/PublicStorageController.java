package IFFPO_Web_Platform.controller;

import IFFPO_Web_Platform.entity.Document;
import IFFPO_Web_Platform.repository.DocumentRepository;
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
import java.time.Duration;

@RestController
@RequestMapping("/fichiers")
@RequiredArgsConstructor
public class PublicStorageController {
    private final DocumentRepository documentRepository;
    private final StorageService storageService;

    @GetMapping("/public/**")
    public ResponseEntity<byte[]> afficherImagePublique(HttpServletRequest request) {
        String prefix = request.getContextPath() + "/fichiers/public/";
        String uri = request.getRequestURI();
        if (!uri.startsWith(prefix)) return ResponseEntity.notFound().build();

        String key = uri.substring(prefix.length());
        Document document = documentRepository.findByStorageKey(key)
                .orElseThrow(() -> new IllegalArgumentException("Fichier introuvable."));
        if (!document.isPublic()) return ResponseEntity.notFound().build();
        if (document.getTypeDocument() == null
                || !(document.getTypeDocument().name().equals("ACTUALITE")
                || document.getTypeDocument().name().equals("PHOTO_FORMATEUR"))) {
            return ResponseEntity.notFound().build();
        }

        byte[] bytes = storageService.read(key);
        MediaType mediaType = document.getContentType() == null
                ? MediaType.APPLICATION_OCTET_STREAM
                : MediaType.parseMediaType(document.getContentType());
        return ResponseEntity.ok()
                .contentType(mediaType)
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePublic())
                .header(HttpHeaders.X_CONTENT_TYPE_OPTIONS, "nosniff")
                .body(bytes);
    }
}
