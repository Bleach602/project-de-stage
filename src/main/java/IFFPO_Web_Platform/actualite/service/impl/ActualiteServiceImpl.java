package IFFPO_Web_Platform.actualite.service.impl;

import IFFPO_Web_Platform.actualite.dto.ActualiteDTO;
import IFFPO_Web_Platform.actualite.domain.Actualites;
import IFFPO_Web_Platform.common.validation.FileValidationService;
import IFFPO_Web_Platform.document.domain.Document;
import IFFPO_Web_Platform.document.domain.TypeDocument;
import IFFPO_Web_Platform.actualite.repository.ActualiteRepository;
import IFFPO_Web_Platform.actualite.service.ActualiteService;
import IFFPO_Web_Platform.document.service.DocumentService;
import IFFPO_Web_Platform.stockage.service.FileStorageService;
import IFFPO_Web_Platform.stockage.provider.StorageService;
import lombok.RequiredArgsConstructor;
import org.apache.tika.Tika;
import IFFPO_Web_Platform.common.config.CacheConfig;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ActualiteServiceImpl implements ActualiteService {

    private final FileValidationService fileValidationService;

    private final ActualiteRepository actualiteRepository;
    private final FileStorageService fileStorageService;
    private final DocumentService documentService;
    private final StorageService storageService;


    @Override
    public ActualiteDTO trouverParId(Long id) {

        Actualites actualites = actualiteRepository.findByIdWithPhoto(id)
                .orElseThrow(()-> new RuntimeException("Actualité introuvable"));

        return convertToDTO(actualites);
    }

    @Override
    @Cacheable(cacheNames = CacheConfig.CACHE_ACTUALITES,
            key = "#p0 + ':' + #p1 + ':' + (#p2 == null ? '' : #p2.trim().toLowerCase())")
    public Page<ActualiteDTO> trouverActualites(int page, int size, String motCle) {

        LocalDateTime maintenant = LocalDateTime.now();

        Pageable pageable = PageRequest.of(page, size);

        Page<Actualites> resultats;

        if (motCle == null || motCle.trim().isEmpty()) {
            resultats = actualiteRepository.trouverActualites(maintenant, pageable);

        } else {
            resultats = actualiteRepository.rechercherActualites(maintenant, motCle.trim(), pageable);
        }

        return resultats.map(this::convertToDTO);
    }

    @Override
    @Cacheable(cacheNames = CacheConfig.CACHE_ARCHIVES,
            key = "#p0 + ':' + #p1 + ':' + (#p2 == null ? '' : #p2.trim().toLowerCase())")
    public Page<ActualiteDTO> trouverArchives(int page, int size, String motCle) {

        LocalDateTime maintenant = LocalDateTime.now();

        Pageable pageable = PageRequest.of(page, size);

        Page<Actualites> resultats;

        if (motCle == null || motCle.trim().isEmpty()) {
            resultats = actualiteRepository.trouverArchives(maintenant, pageable);
        } else {
            resultats = actualiteRepository.rechercherArchives(maintenant, motCle.trim(), pageable);
        }

        return resultats.map(this::convertToDTO);
    }

    @Override
    @CacheEvict(cacheNames = {CacheConfig.CACHE_ACTUALITES, CacheConfig.CACHE_ARCHIVES}, allEntries = true)
    public void createActualite(ActualiteDTO dto) {

        if (dto.getImage() == null || dto.getImage().isEmpty()) {
            throw new RuntimeException("L'image de l'actualité est obligatoire");
        }

        LocalDateTime datePublication = LocalDateTime.now();


        Actualites actualites = new Actualites();


        actualites.setTitre(dto.getTitre());
        actualites.setDescription(dto.getDescription());
        actualites.setDateEvenement(dto.getDateEvenement());
        actualites.setDatePublication(datePublication);

        actualites.setDateEXpiration(datePublication.plusDays(14));
        //actualites.setDateEXpiration(datePublication.(2));

        // Sauvegarde de la photo dans le stockage configuré
        MultipartFile photo = fileValidationService.validateImage(dto.getImage());

        Document actu = fileStorageService.saveDocument(photo, TypeDocument.ACTUALITE, "Actualites");

        //  Synchronisation bidirectionnelle
        actualites.setPhoto(actu);
        actu.setActualites(actualites);

        actualiteRepository.save(actualites);

    }

    @Override
    @CacheEvict(cacheNames = {CacheConfig.CACHE_ACTUALITES, CacheConfig.CACHE_ARCHIVES}, allEntries = true)
    public void updateActualite(Long id, ActualiteDTO dto) throws IOException{

        Actualites actualites = actualiteRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Actualité introuvable")
                );

        actualites.setTitre(dto.getTitre());
        actualites.setDescription(dto.getDescription());
        actualites.setDateEvenement(dto.getDateEvenement());


            // Remplacer la photo si présente
            if (dto.getImage() != null && !dto.getImage().isEmpty()) {

                Document actu = documentService.remplacerPhoto_Actualite(
                        actualites.getId(),
                        dto.getImage()
                );

                //  Synchronisation bidirectionnelle
                actualites.setPhoto(actu);
                actu.setActualites(actualites);

        }

        actualiteRepository.save(actualites);
    }

    @Override
    @CacheEvict(cacheNames = {CacheConfig.CACHE_ACTUALITES, CacheConfig.CACHE_ARCHIVES}, allEntries = true)
    public void deleteActualite(Long id) {

        Actualites actualites = actualiteRepository.findById(id)
                .orElseThrow(()-> new RuntimeException("Actualité introuvable"));

        Document photo = actualites.getPhoto();
        actualiteRepository.delete(actualites);
        if (photo != null) {
            fileStorageService.deleteFile(photo);
        }
    }

    //CONVERTIR EN DTO
    private ActualiteDTO convertToDTO(Actualites actualites){

        ActualiteDTO actualiteDTO = new ActualiteDTO();

        actualiteDTO.setId(actualites.getId());
        actualiteDTO.setTitre(actualites.getTitre());
        actualiteDTO.setDescription(actualites.getDescription());
        actualiteDTO.setDatePublication(actualites.getDatePublication());
        actualiteDTO.setDateEvenement(actualites.getDateEvenement());
        actualiteDTO.setDateEXpiration(actualites.getDateEXpiration());

        if (actualites.getPhoto() != null && actualites.getPhoto().getStorageKey() != null) {
            actualiteDTO.setPhotoUrl(storageService.publicUrl(actualites.getPhoto().getStorageKey()));
        }

        return actualiteDTO;
    }

    // utilitaire pour securisé les images televerser


}
