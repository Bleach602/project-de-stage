package IFFPO_Web_Platform.service;

import IFFPO_Web_Platform.entity.Document;
import IFFPO_Web_Platform.entity.enums.TypeDocument;
import org.springframework.web.multipart.MultipartFile;

public interface FileStorageService {
    Document savePhoto(MultipartFile file);
    Document saveDocument(MultipartFile file, TypeDocument typeDocument, String dossier);
    void deleteFile(Document document);
}
