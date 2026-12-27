package IFFPO_Web_Platform.document.service;

import IFFPO_Web_Platform.document.dto.DocumentDTO;
import IFFPO_Web_Platform.document.domain.Document;
import jakarta.transaction.Transactional;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.List;

public interface DocumentService {

    List<DocumentDTO> getDocuments(String email);

    void remplacerDocument(Long documentId, MultipartFile nouveauFichier, String email) throws IOException;

    ResponseEntity<Resource> voirDocument(Long id);

    ResponseEntity<Resource> voirDocumentCandidat(Long id, String email);

    @Transactional Document remplacerPhotoFormateur_and_Actualite(Long documentId, MultipartFile nouveauFichier) throws IOException;

    @Transactional Document remplacerPhoto_Actualite(Long documentId, MultipartFile nouveauFichier) throws IOException;
}
