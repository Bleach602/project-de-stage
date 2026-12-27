package IFFPO_Web_Platform.candidature.controller;

import IFFPO_Web_Platform.candidature.domain.Candidature;
import IFFPO_Web_Platform.inscription.domain.FicheInscription;
import IFFPO_Web_Platform.candidature.domain.SessionCandidature;
import IFFPO_Web_Platform.utilisateur.domain.Utilisateur;
import IFFPO_Web_Platform.candidature.domain.StatutCandidature;
import IFFPO_Web_Platform.document.domain.TypeDocument;
import IFFPO_Web_Platform.formation.repository.FiliereRepository;
import IFFPO_Web_Platform.candidature.repository.SessionRepository;
import IFFPO_Web_Platform.formation.repository.SpecialiteRepository;
import IFFPO_Web_Platform.utilisateur.repository.UtilisateurRepository;
import IFFPO_Web_Platform.candidature.service.CandidatureService;
import IFFPO_Web_Platform.document.service.DocumentService;
import IFFPO_Web_Platform.pdf.generation.PdfGeneratorService;
import IFFPO_Web_Platform.audit.service.AuditService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/dashboard/candidatures")
@PreAuthorize("hasAuthority('PERM_GESTION_CANDIDATURE')")
public class CandidatureController {
    private static final int TAILLE_PAGE = 10;

    private final CandidatureService candidatureService;
    private final SessionRepository sessionRepository;
    private final SpecialiteRepository specialiteRepository;
    private final FiliereRepository filiereRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final PdfGeneratorService pdfGeneratorService;
    private final AuditService auditService;

    public CandidatureController(CandidatureService candidatureService, SessionRepository sessionRepository,
                                 SpecialiteRepository specialiteRepository, FiliereRepository filiereRepository, UtilisateurRepository utilisateurRepository, PdfGeneratorService pdfGeneratorService, AuditService auditService) {
        this.candidatureService = candidatureService;
        this.sessionRepository = sessionRepository;
        this.specialiteRepository = specialiteRepository;
        this.filiereRepository = filiereRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.pdfGeneratorService = pdfGeneratorService;
        this.auditService = auditService;
    }

    @GetMapping
    public String liste(@RequestParam(required = false) Long sessionId,
                        @RequestParam(required = false) StatutCandidature statut,
                        @RequestParam(required = false) Long filiereId,
                        @RequestParam(required = false) Long specialiteId,
                        @RequestParam(required = false) String recherche,
                        @RequestParam(defaultValue = "0") int page,
                        Model model){

        Pageable pageable = PageRequest.of(page, TAILLE_PAGE);
        Page<Candidature> resultat = candidatureService.listerAvecFiltres(sessionId, statut,
                filiereId, specialiteId, recherche, pageable);

        model.addAttribute("candidatures", resultat);

        Map<StatutCandidature, Long> statistiques =
                candidatureService.statistiquesAvecFiltres(sessionId, filiereId, specialiteId);
        long totalCandidatures = candidatureService.compterAvecFiltres(
                sessionId, filiereId, specialiteId);

        model.addAttribute("totalCandidatures", totalCandidatures);
        model.addAttribute("nombreEnAttente", statistiques.getOrDefault(StatutCandidature.EN_ATTENTE, 0L));
        model.addAttribute("nombreValidees", statistiques.getOrDefault(StatutCandidature.VALIDER, 0L));
        model.addAttribute("nombreRejetees", statistiques.getOrDefault(StatutCandidature.REJETEE, 0L));
        model.addAttribute("nombreEnCorrection",
                statistiques.getOrDefault(StatutCandidature.EN_COURS_DE_CORRECTION, 0L));

        model.addAttribute("sessionId", sessionId);
        model.addAttribute("statut", statut);
        model.addAttribute("filiereId", filiereId);
        model.addAttribute("specialiteId", specialiteId);
        model.addAttribute("recherche", recherche);
        model.addAttribute("toutesLesSessions", sessionRepository.findAll());
        model.addAttribute("tousLesStatuts", StatutCandidature.values());
        model.addAttribute("toutesLesFilieres", filiereRepository.findAll());
        model.addAttribute("toutesLesSpecialites", specialiteRepository.findAll());

        return "admin/candidatures/liste";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model){
        model.addAttribute("candidature", candidatureService.trouverParId(id));

        return "admin/candidatures/detail";
    }


    @PostMapping("/{id}/valider")
    public String valider(@PathVariable Long id, Authentication authentication, RedirectAttributes redirectAttributes){

        try {
            String whatsappUrl  =   candidatureService.valider(id);
            Candidature cible = candidatureService.trouverParId(id);
            String cibleLabel = cible.getReference() + " — " + cible.getUtilisateur().getNom()
                    + " " + cible.getUtilisateur().getPrenom() + " — " + cible.getUtilisateur().getEmail()
                    + " — " + cible.getSpecialite().getNom();
            auditService.enregistrer(authentication, "CANDIDATURE", "Validation d'une candidature", cibleLabel, id);

            redirectAttributes.addFlashAttribute("succes",
                    "Cette candidature a été validée avec succès.");

            return "redirect:" + whatsappUrl;

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("erreur",
                    e.getMessage());
        }

        return "redirect:/dashboard/candidatures/" + id;

    }

    @PostMapping("/{id}/rejeter")
    public String rejeter(@PathVariable Long id, @RequestParam String motifRejet, Authentication authentication,
                          RedirectAttributes redirectAttributes){

        try {

            String whatsappUrl = candidatureService.rejeter(id, motifRejet);
            Candidature cible = candidatureService.trouverParId(id);
            String cibleLabel = cible.getReference() + " — " + cible.getUtilisateur().getNom()
                    + " " + cible.getUtilisateur().getPrenom() + " — " + cible.getUtilisateur().getEmail()
                    + " — " + cible.getSpecialite().getNom();
            auditService.enregistrer(authentication, "CANDIDATURE", "Rejet d'une candidature", cibleLabel, id);

            redirectAttributes.addFlashAttribute("succes",
                    "Candidature rejetée.");

            return "redirect:" + whatsappUrl;

        } catch (Exception e){
            redirectAttributes.addFlashAttribute("erreur",
                    e.getMessage());
        }
        return "redirect:/dashboard/candidatures/" + id;

    }

    @PostMapping("/{id}/demander-correction")
    public String demanderCorrection(
            @PathVariable Long id,
            @RequestParam(required = false) List<TypeDocument> documents,
            @RequestParam String messageCorrection,
            RedirectAttributes redirectAttributes) {

        try {
            // ⚠️ vérif : au moins un document coché
            if (documents == null || documents.isEmpty()) {
                throw new IllegalArgumentException(
                        "Veuillez sélectionner au moins un document à corriger.");
            }

            String whatsappUrl = candidatureService.demanderCorrection(
                    id, documents, messageCorrection);

            redirectAttributes.addFlashAttribute("succes",
                    "Demande de correction envoyée au candidat");

            return "redirect:" + whatsappUrl;

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("erreur", e.getMessage());
        }

        return "redirect:/dashboard/candidatures/" + id;
    }



    // telecharger la fiche du candiadt
    @GetMapping("{id}/fiche/pdf")
    public void maFiche( @PathVariable Long id,
                        HttpServletResponse response, RedirectAttributes redirectAttributes) {

        try{

            Candidature candidature = candidatureService.trouverParId(id);

            FicheInscription fiche = candidature.getFicheInscription();

            if (fiche == null){
                response.sendError(HttpServletResponse.SC_NOT_FOUND, "Pas de fiche associée à cette candidature");
                return;
            }

            pdfGeneratorService.telechargerPdf(candidature.getUtilisateur(), response);


        }
        catch(Exception e){
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Vous n'avez pas encore generer votre fiche ! veuillez " +
                            " cliquer sur le menu ma fiche ");
        }

    }

}
