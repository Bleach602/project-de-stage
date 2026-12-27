package IFFPO_Web_Platform.candidature.service;

import IFFPO_Web_Platform.candidature.domain.Candidature;
import IFFPO_Web_Platform.candidature.domain.SessionCandidature;
import IFFPO_Web_Platform.candidature.repository.CandidatureRepository;
import IFFPO_Web_Platform.candidature.repository.SessionRepository;
import IFFPO_Web_Platform.candidature.domain.StatutCandidature;
import IFFPO_Web_Platform.candidature.domain.StatutSession;
import IFFPO_Web_Platform.candidature.specification.CandidatureSpecification;
import IFFPO_Web_Platform.common.validation.FileValidationService;
import IFFPO_Web_Platform.document.domain.Document;
import IFFPO_Web_Platform.document.domain.TypeDocument;
import IFFPO_Web_Platform.document.repository.DocumentRepository;
import IFFPO_Web_Platform.inscription.domain.FicheInscription;
import IFFPO_Web_Platform.inscription.repository.FicheInscriptionRepository;
import IFFPO_Web_Platform.notification.domain.TypeNotification;
import IFFPO_Web_Platform.notification.service.NotificationService;
import IFFPO_Web_Platform.stockage.service.FileStorageService;
import IFFPO_Web_Platform.utilisateur.domain.Utilisateur;
import IFFPO_Web_Platform.utilisateur.repository.UtilisateurRepository;
import org.springframework.data.jpa.domain.PredicateSpecification;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.apache.tika.Tika;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RequiredArgsConstructor
@Service
@Slf4j
public class CandidatureServiceImpl implements CandidatureService {

    private final FileValidationService fileValidationService;

    private final UtilisateurRepository utilisateurRepository;

    private final CandidatureRepository candidatureRepository;

    private final FicheInscriptionRepository ficheRepository;

    private final SessionRepository sessionRepository;

    private final DocumentRepository documentRepository;

    private final FileStorageService fileStorageService;

    private final ReferenceGeneratorCandidature referenceGeneratorCandidature;
    private final NotificationService notificationService;




    @Override
    public Page<Candidature> listerAvecFiltres(Long sessionId, StatutCandidature statut,
                                               Long filiereId, Long specialiteId, Pageable pageable) {
        return listerAvecFiltres(sessionId, statut, filiereId, specialiteId, null, pageable);
    }

    @Override
    public Page<Candidature> listerAvecFiltres(Long sessionId, StatutCandidature statut,
                                               Long filiereId, Long specialiteId, String recherche,
                                               Pageable pageable) {
        return candidatureRepository.findAll(
                CandidatureSpecification.avecFiltres(sessionId, statut,
                        filiereId, specialiteId, recherche), pageable);
    }

    @Override
    public Map<StatutCandidature, Long> statistiquesAvecFiltres(
            Long sessionId, Long filiereId, Long specialiteId) {
        Map<StatutCandidature, Long> statistiques = new EnumMap<>(StatutCandidature.class);
        for (StatutCandidature statut : StatutCandidature.values()) {
            statistiques.put(statut, 0L);
        }

        for (Object[] ligne : candidatureRepository.compterCandidaturesParStatutAvecFiltres(
                sessionId, filiereId, specialiteId)) {
            statistiques.put((StatutCandidature) ligne[0], (Long) ligne[1]);
        }
        return statistiques;
    }

    @Override
    public long compterAvecFiltres(Long sessionId, Long filiereId, Long specialiteId) {
        return candidatureRepository.count(
                (PredicateSpecification<Candidature>) CandidatureSpecification.avecFiltres(sessionId, null, filiereId, specialiteId));
    }

    @Override
    public Candidature trouverParId(Long id) {
        return candidatureRepository.findById(id)
                .orElseThrow(()->new RuntimeException("Candidature introuvable"));
    }


    @Override
    @Transactional
    public String valider(Long id) {

        Candidature candidature = trouverParId(id);

        verifierTransitionDepuisEnAttente(candidature);
        candidature.setStatutCandidature(StatutCandidature.VALIDER);
        candidature.setDateValidation(LocalDate.now());
        candidatureRepository.save(candidature);
        notificationService.creerPourUtilisateur(candidature.getUtilisateur().getEmail(),
                "Félicitations ! Candidature validée",
                messageValidation(candidature),
                TypeNotification.SUCCESS, "fa-check-circle", "/candidat/dashboard");

        // Retourner l'URL WhatsApp
        return genererUrlWhatsApp(id);
    }



    @Override
    @Transactional
    public String rejeter(Long id, String motifRejet) {

        if (motifRejet == null || motifRejet.isBlank()){
            throw new IllegalArgumentException("Le motif du rejet est obligatoire.");
        }

        Candidature candidature = trouverParId(id);

        verifierTransitionDepuisEnAttente(candidature);
        candidature.setStatutCandidature(StatutCandidature.REJETEE);
        candidature.setMotifRejet(motifRejet);
        candidatureRepository.save(candidature);
        notificationService.creerPourUtilisateur(candidature.getUtilisateur().getEmail(),
                "Décision concernant votre candidature",
                messageRejet(candidature),
                TypeNotification.ERROR, "fa-times-circle", "/candidat/dashboard");

        // Retourner l'URL WhatsApp
        return genererUrlWhatsApp(id);

    }


    @Override
    @Transactional
    public String demanderCorrection(Long id,
                                     List<TypeDocument> documents,
                                     String messageCorrection) {

        if (messageCorrection == null || messageCorrection.isBlank()) {
            throw new IllegalArgumentException("Message de correction est obligatoire.");
        }

        if (documents == null || documents.isEmpty()) {
            throw new IllegalArgumentException(
                    "Veuillez sélectionner au moins un document à corriger.");
        }

        Candidature candidature = trouverParId(id);

        // Vérifie que la limite de 2 corrections n'est pas atteinte
        if (candidature.getNombreTentativesCorrection() >= 2) {
            throw new IllegalStateException(
                    "Limite de corrections atteinte (maximum 2).");
        }

        verifierTransitionDepuisEnAttente(candidature);

        // ✅ Remplir la liste des docs à corriger
        candidature.getDocumentsACorriger().clear();
        candidature.getDocumentsACorriger().addAll(documents);

        candidature.setStatutCandidature(StatutCandidature.EN_COURS_DE_CORRECTION);
        candidature.setMessageCorrection(messageCorrection);

        candidatureRepository.save(candidature);
        notificationService.creerPourUtilisateur(candidature.getUtilisateur().getEmail(),
                "Action requise : correction de votre dossier",
                messageCorrection(candidature),
                TypeNotification.WARNING, "fa-exclamation-triangle", "/candidat/dashboard");

        return genererUrlWhatsApp(id);
    }



    @Override
    public void verifierTransitionDepuisEnAttente(Candidature candidature) {

        if (candidature.getStatutCandidature() != StatutCandidature.EN_ATTENTE){
            throw new IllegalStateException("Action possible que depuis le statut EN_ATTENTE " +
                    "Statut actuel : " + candidature.getStatutCandidature());
        }

    }
    /*
    *  La méthode verifierTransitionDepuisEnAttente() empeche toute action
    *   admin ( VALIDER, REJETER) si la candidature n'est pas EN_ATTENTE
    * ce qui bloque toute tentative sur une candidature déjà
    * VALIDER, REJETER, EN_COURS_DE_CORRECTION
    */



    // de mon côté
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deposerCandidature(
            String utilisateurEmail,
            MultipartFile cni,
            MultipartFile diplome,
            MultipartFile acte
    ) throws IOException {

        /**
         * Recherche de l'utilisateur connecté.
         */
        Utilisateur utilisateur = utilisateurRepository
                .findByEmail(utilisateurEmail)
                .orElseThrow(() ->
                        new RuntimeException("Utilisateur introuvable."));

        /**
         * Un candidat ne peut déposer que deux candidatures.
         */
        long nombreCandidatures =
                candidatureRepository.countByUtilisateur(utilisateur);

        if (nombreCandidatures >= 2) {
            throw new RuntimeException(
                    "Vous avez déjà atteint la limite de deux candidatures.");
        }


        /**
         * Recherche de la fiche d'inscription du candidat.
         */
        FicheInscription fiche =
                ficheRepository
                        .findByUtilisateur(utilisateur)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Aucune fiche d'inscription trouvée."));

        /**
         * Vérifie que la fiche possède une spécialité.
         */
        if (fiche.getSpecialite() == null) {
            throw new RuntimeException(
                    "Aucune spécialité n'est associée à votre fiche d'inscription.");
        }

        /**
         * Vérifie que le candidat n'a pas déjà déposé une candidature
         * pour cette spécialité.
         */
        boolean dejaCandidat =
                candidatureRepository.existsByUtilisateurAndSpecialite(
                        utilisateur,
                        fiche.getSpecialite());

        if (dejaCandidat) {
            throw new RuntimeException(
                    "Vous avez déjà déposé une candidature pour cette spécialité.");
        }

        SessionCandidature session =
                sessionRepository
                        .findByStatutSession(
                                StatutSession.OUVERTE)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Aucune session de candidature n'est ouverte."));


        /**
         * Création de la candidature.
         */
        Candidature candidature = new Candidature();

        candidature.setUtilisateur(utilisateur);

        candidature.setFicheInscription(fiche);

/**
 * La spécialité est automatiquement récupérée
 * depuis la fiche d'inscription.
 */
        candidature.setSpecialite(
                fiche.getSpecialite());

        candidature.setSessionCandidature(session);

        candidature.setDateCandidature(LocalDate.now());

        candidature.setStatutCandidature(
                StatutCandidature.EN_ATTENTE);

        // 1. Valider les trois pièces avant tout transfert vers B2.
        MultipartFile cniValidee = fileValidationService.validateImage(cni);
        MultipartFile diplomeValide = fileValidationService.validateImage(diplome);
        MultipartFile acteValide = fileValidationService.validateImage(acte);


// 2. Générer la référence avant la persistance.
        candidature.setReference(
                referenceGeneratorCandidature.generateReference(
                        candidature.getSpecialite(),
                        candidature.getDateCandidature()
                )
        );

// 3. Persister réellement la candidature avant les documents.
        candidatureRepository.saveAndFlush(candidature);

// 4. Envoyer les trois documents en un seul traitement groupé.
        List<Document> documents = fileStorageService.saveDocuments(
                List.of(cniValidee, diplomeValide, acteValide),
                List.of(
                        TypeDocument.CNI,
                        TypeDocument.DIPLOME,
                        TypeDocument.ACTE_NAISSANCE
                ),
                List.of("cni", "diplome", "acte_naissance")
        );

// 5. Programmer le nettoyage des fichiers distants si la transaction SQL échoue.
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCompletion(int status) {
                            if (status != TransactionSynchronization.STATUS_COMMITTED) {
                                for (Document document : documents) {
                                    try {
                                        fileStorageService.deleteFile(document);
                                    } catch (RuntimeException cleanupError) {
                                        log.error(
                                                "Impossible de nettoyer un document après l'annulation de la candidature : {}",
                                                document.getStorageKey(),
                                                cleanupError
                                        );
                                    }
                                }
                            }
                        }
                    }
            );
        }

// 6. Associer les documents à la candidature persistée.
        documents.forEach(candidature::addDocument);

// 7. Enregistrer les associations.
        documentRepository.saveAll(documents);
        notificationService.creerPourUtilisateur(utilisateur.getEmail(), "Candidature déposée",
                "Votre candidature en " + candidature.getSpecialite().getNom()
                        + " a été enregistrée avec succès.",
                TypeNotification.INFO, "fa-file-alt", "/candidat/dashboard");
        notificationService.notifierPermission("PERM_GESTION_CANDIDATURE", "Nouvelle candidature",
                utilisateur.getPrenom() + " " + utilisateur.getNom() + " a déposé une candidature en "
                        + candidature.getSpecialite().getNom() + ".",
                TypeNotification.INFO, "bx-file", "/dashboard/candidatures/" + candidature.getId());

    }


    @Override
    @Transactional
    public boolean candidatureValidee(String email) {

        /*
         * Recherche de l'utilisateur connecté.
         */
        Utilisateur utilisateur = utilisateurRepository
                .findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("Utilisateur introuvable."));

        /*
         * Recherche de la dernière candidature.
         */
        return candidatureRepository
                .findFirstByUtilisateurOrderByDateCandidatureDesc(utilisateur)
                .map(candidature ->
                        candidature.getStatutCandidature()
                                == StatutCandidature.VALIDER)
                .orElse(false);
    }


    @Override
    public Optional<Candidature> findDerniereCandidature(String email) {
        Utilisateur utilisateur = utilisateurRepository
                .findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Utilisateur introuvable."));
        return candidatureRepository
                .findFirstByUtilisateurOrderByDateCandidatureDesc(utilisateur);
    }






    public String genererUrlWhatsApp(Long id) {
        Candidature candidature = trouverParId(id);
        String contact = candidature.getUtilisateur().getTelephone().replaceAll("[^0-9]", "");

        // Si le numéro ne commence pas par +237, on l'ajoute
        if (!contact.startsWith("237")) {
            contact = "237" + contact;
        }

        // Construire le message selon le statut
        String message = construireMessage(candidature);

        // Encoder le message pour URL
        String encodedMessage = URLEncoder.encode(message, StandardCharsets.UTF_8);

        // Retourner l'URL WhatsApp
        return "https://wa.me/" + contact + "?text=" + encodedMessage;
    }

    /**
     * Messages partagés entre les notifications internes et WhatsApp.
     * Les informations essentielles restent identiques sur les deux canaux.
     */
    private String messageValidation(Candidature candidature) {
        return String.format(
                "Félicitations ! Votre candidature en « %s » a été validée par l'administration. "
                        + "Nous vous prions de bien vouloir vous présenter à l'institut afin de régler vos frais d'inscription "
                        + "et de finaliser votre inscription administrative.",
                candidature.getSpecialite().getNom()
        );
    }

    private String messageRejet(Candidature candidature) {
        return String.format(
                "Après examen de votre candidature en « %s », nous sommes au regret de vous informer "
                        + "qu'elle n'a pas été retenue. Motif : %s. "
                        + "Nous vous remercions de l'intérêt porté à notre institut.",
                candidature.getSpecialite().getNom(),
                candidature.getMotifRejet()
        );
    }

    private String libelleDocument(TypeDocument document) {
        return switch (document) {
            case CNI -> "Carte nationale d'identité (CNI)";
            case ACTE_NAISSANCE -> "Acte de naissance";
            case DIPLOME -> "Diplôme";
            case RELEVE_NOTES -> "Relevé de notes";
            case CERTIFICAT_MEDICAL -> "Certificat médical";
            case PHOTO_IDENTITE -> "Photo d'identité";
            case FICHE_INSCRIPTION -> "Fiche d'inscription";
            case RECU_PAIEMENT -> "Reçu de paiement";
            case PHOTO_FORMATEUR -> "Photo du formateur";
            case ACTUALITE -> "Document d'actualité";
            case AUTRE -> "Autre document";
        };
    }

    private String documentsACorriger(Candidature candidature) {
        if (candidature.getDocumentsACorriger() == null
                || candidature.getDocumentsACorriger().isEmpty()) {
            return "les documents signalés dans votre espace candidat";
        }
        return candidature.getDocumentsACorriger().stream()
                .map(this::libelleDocument)
                .sorted()
                .collect(java.util.stream.Collectors.joining(", "));
    }

    private String messageCorrection(Candidature candidature) {
        return String.format(
                "Après vérification de votre candidature en « %s », certains éléments de votre dossier doivent être corrigés. "
                        + "Documents concernés : %s. Motif : %s. "
                        + "Veuillez vous connecter à votre espace candidat, rubrique « Mes documents », "
                        + "pour transmettre les pièces corrigées. Cette démarche est nécessaire à la poursuite de l'étude de votre dossier.",
                candidature.getSpecialite().getNom(),
                documentsACorriger(candidature),
                candidature.getMessageCorrection()
        );
    }

    /**
     * Prépare un message WhatsApp adapté à la décision administrative.
     */
    private String construireMessage(Candidature candidature) {
        String prenom = candidature.getUtilisateur().getPrenom();
        String nom = candidature.getUtilisateur().getNom();

        if (candidature.getStatutCandidature() == StatutCandidature.VALIDER) {
            return String.format("Bonjour %s %s,\n\n%s",
                    prenom, nom, messageValidation(candidature));
        }

        if (candidature.getStatutCandidature() == StatutCandidature.EN_COURS_DE_CORRECTION) {
            return String.format("Bonjour %s %s,\n\n%s",
                    prenom, nom, messageCorrection(candidature));
        }

        return String.format("Bonjour %s %s,\n\n%s",
                prenom, nom, messageRejet(candidature));
    }
}



