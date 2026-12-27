package IFFPO_Web_Platform.inscription.service;


import IFFPO_Web_Platform.common.validation.FileValidationService;
import IFFPO_Web_Platform.inscription.dto.FicheInscriptionDTO;
import IFFPO_Web_Platform.document.domain.Document;
import IFFPO_Web_Platform.inscription.domain.FicheInscription;
import IFFPO_Web_Platform.formation.domain.Specialite;
import IFFPO_Web_Platform.utilisateur.domain.Utilisateur;
import IFFPO_Web_Platform.inscription.repository.FicheInscriptionRepository;
import IFFPO_Web_Platform.formation.repository.SpecialiteRepository;
import IFFPO_Web_Platform.utilisateur.repository.UtilisateurRepository;
import IFFPO_Web_Platform.inscription.service.FicheInscriptionService;
import IFFPO_Web_Platform.stockage.service.FileStorageService;
import IFFPO_Web_Platform.pdf.queue.PdfGenerationWorker;
import IFFPO_Web_Platform.pdf.domain.StatutGenerationPdf;
import org.springframework.core.task.TaskRejectedException;
import lombok.extern.slf4j.Slf4j;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.apache.tika.Tika;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
@Slf4j
@RequiredArgsConstructor
@Service
public class FicheInscriptionServiceImpl implements FicheInscriptionService {

    private final FileValidationService fileValidationService;

    private final FicheInscriptionRepository ficheRepository;

    private final UtilisateurRepository utilisateurRepository;

    private final FileStorageService fileStorageService;
    private final SpecialiteRepository specialiteRepository;
    private final PdfGenerationWorker pdfGenerationWorker;




    @Override
    public FicheInscription enregistrer(FicheInscriptionDTO fiche, String emailUtilisateur) {

        Utilisateur utilisateur = utilisateurRepository
                .findByEmail(emailUtilisateur)
                .orElseThrow(() ->
                        new RuntimeException("Utilisateur introuvable"));


        /*
         * Vérifie si le candidat possède déjà
         * une fiche d'inscription.
         *
         * Chaque candidat ne peut avoir
         * qu'une seule fiche.
         */
        if (utilisateur.getFicheInscription() != null) {

            throw new RuntimeException(
                    "Vous avez déjà enregistré votre fiche d'inscription.");
        }

        Specialite specialite = specialiteRepository.findById(fiche.getSpecialiteId())
                .orElseThrow(() -> new EntityNotFoundException("Spécialité introuvable avec l'ID : " + fiche.getSpecialiteId()));

        FicheInscription ficheInscription = new FicheInscription();
        ficheInscription.setDateNaissance(fiche.getDateNaissance());
        ficheInscription.setLieuNaissance(fiche.getLieuNaissance());
        ficheInscription.setSexe(fiche.getSexe());
        ficheInscription.setAdresse(fiche.getAdresse());
        ficheInscription.setDiplomePlusEleve(fiche.getDiplomePlusEleve());
        ficheInscription.setAnneeObtention(fiche.getAnneeObtention());
        ficheInscription.setHandicap(fiche.getHandicap());
        ficheInscription.setPrecisionHandicap(fiche.getPrecisionHandicap());
        ficheInscription.setMaladie(fiche.getMaladie());
        ficheInscription.setPrecisionMaladie(fiche.getPrecisionMaladie());
        ficheInscription.setNomResponsable(fiche.getNomResponsable());
        ficheInscription.setPrenomResponsable(fiche.getPrenomResponsable());
        ficheInscription.setTelephoneResponsable(fiche.getTelephoneResponsable());
        ficheInscription.setAdresseResponsable(fiche.getAdresseResponsable());
        ficheInscription.setStatutResponsable(fiche.getStatutResponsable());

        ficheInscription.setSpecialite(specialite);

        MultipartFile photo = fileValidationService.validateImage(fiche.getPhoto());

        /*
         * Enregistrement de la photo.
         */
        Document photoDocument = fileStorageService.savePhoto(photo);


        /*
         * Association de la photo
         * à la fiche.
         */
        ficheInscription.setPhotoIdentite(photoDocument);
        /*
         * Association Fiche -> Utilisateur
         */
        ficheInscription.setUtilisateur(utilisateur);

        /*
         * Sauvegarde de la fiche d'inscription.
         */
        ficheInscription.setStatutGenerationPdf(StatutGenerationPdf.EN_ATTENTE);
        FicheInscription ficheSauvegardee =
                ficheRepository.save(ficheInscription);

        /*
         * La génération du PDF est déléguée à un worker distinct.
         * La requête HTTP ne reste plus bloquée pendant le rendu et l'upload.
         */
        try {
            pdfGenerationWorker.generate(ficheSauvegardee.getId());
        } catch (TaskRejectedException exception) {
            ficheSauvegardee.setStatutGenerationPdf(StatutGenerationPdf.ECHEC);
            ficheRepository.save(ficheSauvegardee);
            // La fiche est déjà enregistrée ; seule la génération doit être relancée.
            log.warn("File PDF saturée pour la fiche {} ; génération à relancer.", ficheSauvegardee.getId(), exception);
        }

        return ficheSauvegardee;
    }

    @Override
    public boolean ficheExiste(String email) {

        Utilisateur utilisateur = utilisateurRepository
                .findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("Utilisateur introuvable."));

        return ficheRepository
                .findByUtilisateur(utilisateur)
                .isPresent();
    }




}
