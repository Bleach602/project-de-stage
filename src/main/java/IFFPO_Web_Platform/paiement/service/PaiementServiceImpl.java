package IFFPO_Web_Platform.paiement.service;

import IFFPO_Web_Platform.paiement.exception.CampayException;
import IFFPO_Web_Platform.paiement.gateway.campay.CampayClient;
import IFFPO_Web_Platform.paiement.gateway.campay.CollectRequest;
import IFFPO_Web_Platform.paiement.gateway.campay.CollectResponse;
import IFFPO_Web_Platform.paiement.dto.PaymentRequest;
import IFFPO_Web_Platform.paiement.dto.TransactionStatusResponse;
import IFFPO_Web_Platform.paiement.dto.WebhookRequest;
import IFFPO_Web_Platform.candidature.domain.Candidature;
import IFFPO_Web_Platform.paiement.domain.Paiement;
import IFFPO_Web_Platform.paiement.domain.Recu;
import IFFPO_Web_Platform.utilisateur.domain.Utilisateur;
import IFFPO_Web_Platform.paiement.domain.MobileMoneyOperator;
import IFFPO_Web_Platform.paiement.domain.ModePaiement;
import IFFPO_Web_Platform.paiement.domain.PaymentStatus;
import IFFPO_Web_Platform.candidature.domain.StatutCandidature;
import IFFPO_Web_Platform.notification.domain.TypeNotification;
import IFFPO_Web_Platform.candidature.repository.CandidatureRepository;
import IFFPO_Web_Platform.paiement.repository.PaiementRepository;
import IFFPO_Web_Platform.paiement.repository.RecuRepository;
import IFFPO_Web_Platform.utilisateur.repository.UtilisateurRepository;
import IFFPO_Web_Platform.notification.service.NotificationService;
import IFFPO_Web_Platform.paiement.service.RecuGeneratorService;
import IFFPO_Web_Platform.paiement.util.ReferenceGenerator;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;


@Service
@RequiredArgsConstructor
public class PaiementServiceImpl implements  PaiementService{

    private static final Logger logger =
            LoggerFactory.getLogger(PaiementService.class);

    @Value("${app.payment.enabled:false}")
    private boolean paymentEnabled;

    private void verifierPaiementActive() {
        if (!paymentEnabled) {
            throw new IllegalStateException(
                    "Le paiement en ligne est temporairement désactivé. Veuillez vous présenter à l'institut.");
        }
    }
    private final PaiementRepository repository;
    private final UtilisateurRepository utilisateurRepository;
    private final CampayClient campayClient;
    private final CandidatureRepository candidatureRepository;
    private final RecuRepository recuRepository;
    private final NotificationService notificationService;


    private final RecuGeneratorService recuGeneratorService;

    @Override
    @Transactional
    public Paiement initiatePayment(PaymentRequest request, Authentication authentication) {
        verifierPaiementActive();
        /*
         * 1) Création de l'entité Payment
         */

        String email = authentication.getName();

        Utilisateur utilisateur =
                utilisateurRepository
                        .findByEmail(email)
                        .orElseThrow();

        Candidature candidature =
                candidatureRepository
                        .findFirstByUtilisateurOrderByDateCandidatureDesc(
                                utilisateur)
                        .orElseThrow();

        if(candidature.getStatutCandidature()
                != StatutCandidature.VALIDER){

            throw new RuntimeException(
                    "Votre candidature n'a pas encore été validée.");
        }

        Paiement payment = new Paiement();

        payment.setCandidature(candidature);

        payment.setNomCandidat( utilisateur.getNom()+" "+
                utilisateur.getPrenom());

        payment.setPhoneNumber(request.getPhoneNumber());

        payment.setMontant(request.getAmount());

        payment.setModePaiement(ModePaiement.valueOf(request.getOperator().name()));


        payment.setStatus(PaymentStatus.PENDING);

        payment.setReference(
                ReferenceGenerator.generateReference()
        );

        /*
         * 2) Sauvegarde dans PostgreSQL
         */

        logger.info("========== DEBUT DU PAIEMENT ==========");


        repository.save(payment);

        logger.info("Paiement enregistré en base.");

        /*
         * 3) Construction de la requête CamPay
         */
        logger.info("Envoi de la requête à CamPay...");

        String phone = request.getPhoneNumber();

        if (!phone.startsWith("237")) {
            phone = "237" + phone;


            CollectRequest collectRequest = CollectRequest.builder()

                    .amount(request.getAmount().toString())

                    .currency("XAF")

                    .phoneNumber(phone)

                    .description("Paiement effectué depuis Spring Boot")

                    .externalReference(payment.getReference())

                    .operator(MobileMoneyOperator.valueOf(request.getOperator().name()))

                    .build();

            /*
             * 4) Appel de CamPay
             */

            try {
                CollectResponse response = campayClient.collectPayment(collectRequest);
                logger.info("CollectRequest = {}", collectRequest);
                logger.info("Réponse CamPay : {}", response);

                payment.setExternalReference(
                        response.getReference()
                );
            } catch (Exception e) {
                logger.error("Erreur lors de l'appel à CamPay", e);

                throw new CampayException(
                        "Impossible d'initier le paiement. Veuillez réessayer.");
            }
            /*
             * 5) Sauvegarde de la référence CamPay
             */
        }
        repository.save(payment);
        notificationService.creerPourUtilisateur(email, "Paiement initié",
                "Votre demande de paiement est en cours de traitement.",
                TypeNotification.INFO, "fa-clock", "/candidat/dashboard");

        return payment;
    }

    @Override
    @Transactional
    public Paiement updatePaymentStatus(String reference) {
        verifierPaiementActive();
        System.out.println("========== VERIFICATION DU STATUT ==========");

        // Recherche par référence interne
        Paiement payment = repository
                .findByReference(reference)
                .orElseThrow(() ->
                        new RuntimeException("Paiement introuvable."));

        PaymentStatus ancienStatut = payment.getStatus();

        // Référence CamPay
        String campayReference = payment.getExternalReference();

        // Interrogation CamPay
        TransactionStatusResponse response =
                campayClient.checkTransactionStatus(campayReference);

        System.out.println("Réponse CamPay : " + response);

        switch (response.getStatus()) {

            case "SUCCESSFUL":
                payment.setStatus(PaymentStatus.SUCCESS);

                /*
                 * Générer le reçu uniquement
                 * s'il n'existe pas encore.
                 */

                if (payment.getRecu() == null) {

                    Recu recu = recuGeneratorService.genererRecu(payment);

                    payment.setRecu(recu);

                }
                    break;

            case "FAILED":
                payment.setStatus(PaymentStatus.FAILED);
                break;

            case "EXPIRED":
                payment.setStatus(PaymentStatus.EXPIRED);
                break;

            case "CANCELLED":
                payment.setStatus(PaymentStatus.CANCELLED);
                break;

            default:
                payment.setStatus(PaymentStatus.PENDING);
        }

        repository.save(payment);
        notifierChangementStatut(payment, ancienStatut);

        System.out.println("Nouveau statut : " + payment.getStatus());

        return payment;
    }

    @Override
    @Transactional
    public void processWebhook(WebhookRequest request) {
        verifierPaiementActive();

        System.out.println("========== WEBHOOK CAM PAY ==========");
        System.out.println(request);

        // Recherche du paiement grâce à la référence CamPay
        Paiement payment = repository
                .findByExternalReference(request.getReference())
                .orElseThrow(() ->
                        new RuntimeException("Paiement introuvable."));

        PaymentStatus ancienStatut = payment.getStatus();

        // Conversion du statut CamPay -> Statut interne
        switch (request.getStatus()) {

            case "SUCCESSFUL":
                payment.setStatus(PaymentStatus.SUCCESS);
                if (payment.getRecu() == null) {
                    Recu recu = recuGeneratorService.genererRecu(payment);
                    payment.setRecu(recu);
                }
                break;

            case "FAILED":
                payment.setStatus(PaymentStatus.FAILED);
                break;

            case "EXPIRED":
                payment.setStatus(PaymentStatus.EXPIRED);
                break;

            default:
                payment.setStatus(PaymentStatus.PENDING);
        }

        repository.save(payment);
        notifierChangementStatut(payment, ancienStatut);

        System.out.println("Paiement mis à jour : " + payment.getStatus());
    }

    @Override
    public PaymentStatus getPaymentStatus(String reference) {
        verifierPaiementActive();
        updatePaymentStatus(reference);
        Paiement payment = repository
                .findByReference(reference)
                .orElseThrow(() ->
                        new RuntimeException("Paiement introuvable."));

        return payment.getStatus();
    }



    private void notifierChangementStatut(Paiement paiement, PaymentStatus ancienStatut) {
        if (ancienStatut == paiement.getStatus()) return;
        String email = paiement.getCandidature().getUtilisateur().getEmail();
        switch (paiement.getStatus()) {
            case SUCCESS -> {
                notificationService.creerPourUtilisateur(email, "Paiement validé",
                        "Votre paiement de " + paiement.getMontant() + " FCFA a été validé. Votre reçu est disponible.",
                        TypeNotification.SUCCESS, "fa-check-circle", "/candidat/dashboard");
                Utilisateur candidat = paiement.getCandidature().getUtilisateur();
                notificationService.notifierPermission("PERM_GESTION_CANDIDATURE",
                        "Paiement reçu",
                        "Le paiement de " + paiement.getMontant() + " FCFA de "
                                + candidat.getPrenom() + " " + candidat.getNom()
                                + " pour sa candidature a été confirmé.",
                        TypeNotification.SUCCESS, "bx-check-circle",
                        "/dashboard/candidatures/" + paiement.getCandidature().getId());
            }
            case FAILED -> notificationService.creerPourUtilisateur(email, "Paiement échoué",
                    "Votre paiement n'a pas pu être validé. Vous pouvez réessayer depuis votre tableau de bord.",
                    TypeNotification.ERROR, "fa-times-circle", "/candidat/dashboard");
            case EXPIRED -> notificationService.creerPourUtilisateur(email, "Paiement expiré",
                    "Votre demande de paiement a expiré.", TypeNotification.WARNING, "fa-hourglass-end", "/candidat/dashboard");
            case CANCELLED -> notificationService.creerPourUtilisateur(email, "Paiement annulé",
                    "Votre paiement a été annulé.", TypeNotification.WARNING, "fa-ban", "/candidat/dashboard");
            default -> { }
        }
    }


    @Override
    @Transactional
    public Paiement getDernierPaiement(String email) {
        verifierPaiementActive();

        /*
         * Recherche de l'utilisateur.
         */
        Utilisateur utilisateur = utilisateurRepository
                .findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("Utilisateur introuvable."));

        /*
         * Recherche de la dernière candidature.
         */
        Candidature candidature = candidatureRepository
                .findFirstByUtilisateurOrderByDateCandidatureDesc(utilisateur)
                .orElse(null);

        if (candidature == null) {
            return null;
        }

        /*
         * Recherche du dernier paiement.
         */
        return repository.findFirstByCandidatureUtilisateurOrderByCreatedAtDesc(candidature.getUtilisateur())
                .orElse(null);
    }
}
