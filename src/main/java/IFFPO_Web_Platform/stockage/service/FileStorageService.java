package IFFPO_Web_Platform.stockage.service;

import IFFPO_Web_Platform.entity.Document;
import IFFPO_Web_Platform.entity.enums.TypeDocument;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface FileStorageService {
    Document savePhoto(MultipartFile file);
    Document saveDocument(MultipartFile file, TypeDocument typeDocument, String dossier);
    List<Document> saveDocuments(List<MultipartFile> files, List<TypeDocument> types, List<String> dossiers);
    void deleteFile(Document document);
}
