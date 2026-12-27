package IFFPO_Web_Platform.inscription.controller;

import IFFPO_Web_Platform.inscription.domain.FicheInscription;
import IFFPO_Web_Platform.utilisateur.domain.Utilisateur;
import IFFPO_Web_Platform.pdf.domain.StatutGenerationPdf;
import IFFPO_Web_Platform.inscription.repository.FicheInscriptionRepository;
import IFFPO_Web_Platform.utilisateur.repository.UtilisateurRepository;
import IFFPO_Web_Platform.inscription.service.FicheInscriptionService;
import IFFPO_Web_Platform.pdf.events.PdfGenerationEvents;
import IFFPO_Web_Platform.pdf.queue.PdfGenerationStateService;
import IFFPO_Web_Platform.pdf.queue.PdfGenerationWorker;
import IFFPO_Web_Platform.pdf.generation.PdfGeneratorService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;
import java.util.LinkedHashMap;

@Controller
@RequiredArgsConstructor
@RequestMapping("candidat")
public class FicheInscriptionController {

    private final FicheInscriptionService ficheService;
    private final UtilisateurRepository utilisateurRepository;
    private final PdfGeneratorService pdfGeneratorService;
    private final FicheInscriptionRepository ficheRepository;
    private final PdfGenerationEvents generationEvents;
    private final PdfGenerationWorker generationWorker;
    private final PdfGenerationStateService generationStateService;

    @PostMapping("/fiche/save")
    public String enregistrer(
            @Valid @ModelAttribute("fiche") IFFPO_Web_Platform.inscription.dto.FicheInscriptionDTO dto,
            BindingResult bindingResult,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            Map<String, String> validationErrors = new LinkedHashMap<>();
            bindingResult.getFieldErrors().forEach(error ->
                    validationErrors.putIfAbsent(error.getField(), error.getDefaultMessage()));
            bindingResult.getGlobalErrors().forEach(error ->
                    validationErrors.putIfAbsent("formulaire", error.getDefaultMessage()));
            redirectAttributes.addFlashAttribute("validationErrors", validationErrors);
            redirectAttributes.addFlashAttribute("errorMessage",
                    "La fiche n’a pas été enregistrée. Corrigez les champs signalés ci-dessous.");
            return "redirect:/candidat/dashboard";
        }

        try {
            ficheService.enregistrer(dto, authentication.getName());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Votre fiche a été enregistrée. La génération du PDF se poursuit en arrière-plan.");
        } catch (Exception exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/candidat/dashboard";
    }

    /**
     * Une seule lecture de l'état au chargement de l'interface.
     */
    @GetMapping("/fiche/etat")
    @ResponseBody
    public ResponseEntity<?> etatGeneration(Authentication authentication) {
        return ficheRepository.findByUtilisateur_Email(authentication.getName())
                .<ResponseEntity<?>>map(fiche -> ResponseEntity.ok(Map.of(
                        "ficheId", fiche.getId(),
                        "statut", statut(fiche).name()
                )))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /**
     * Flux serveur -> navigateur. Le propriétaire est contrôlé avant
     * d'ouvrir une connexion longue.
     */
    @GetMapping(value = "/fiche/{id}/evenements", produces = "text/event-stream")
    @ResponseBody
    public ResponseEntity<SseEmitter> suivreGeneration(
            @PathVariable Long id,
            Authentication authentication) {

        FicheInscription fiche = ficheRepository
                .findByIdAndUtilisateur_Email(id, authentication.getName())
                .orElse(null);

        if (fiche == null) {
            return ResponseEntity.notFound().build();
        }

        StatutGenerationPdf initialStatus = statut(fiche);
        try {
            SseEmitter emitter = generationEvents.subscribe(id, initialStatus);

            // Refermer la petite fenêtre entre la lecture initiale et l'abonnement.
            ficheRepository.findByIdAndUtilisateur_Email(id, authentication.getName())
                    .map(this::statut)
                    .filter(latestStatus -> latestStatus != initialStatus)
                    .ifPresent(latestStatus -> generationEvents.publish(id, latestStatus));

            return ResponseEntity.ok()
                    .header("Cache-Control", "no-store, no-transform")
                    .header("X-Accel-Buffering", "no")
                    .body(emitter);
        } catch (IllegalStateException exception) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
        }
    }

    /**
     * Une relance est possible uniquement après un échec, par le propriétaire.
     */
    @PostMapping("/fiche/{id}/relancer")
    @ResponseBody
    public ResponseEntity<?> relancerGeneration(
            @PathVariable Long id,
            Authentication authentication) {

        FicheInscription fiche = ficheRepository
                .findByIdAndUtilisateur_Email(id, authentication.getName())
                .orElse(null);

        if (fiche == null) {
            return ResponseEntity.notFound().build();
        }

        if (statut(fiche) != StatutGenerationPdf.ECHEC || fiche.getFichePdf() != null) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("message", "Cette génération ne peut pas être relancée."));
        }

        if (!generationStateService.claimRetry(id, authentication.getName())) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("message", "Cette génération a déjà été relancée ou n'est plus disponible."));
        }
        try {
            generationWorker.generate(id);
            return ResponseEntity.accepted().body(Map.of("statut", "EN_ATTENTE"));
        } catch (TaskRejectedException exception) {
            generationStateService.update(id, StatutGenerationPdf.ECHEC);
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("message", "Le service est momentanément occupé. Réessayez dans quelques instants."));
        }
    }

    @GetMapping("/attestation/maFiche")
    public void maFiche(Authentication authentication, HttpServletResponse response) {
        Utilisateur utilisateur = utilisateurRepository
                .findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Utilisateur introuvable."));
        pdfGeneratorService.telechargerPdf(utilisateur, response);
    }

    private StatutGenerationPdf statut(FicheInscription fiche) {
        return fiche.getStatutGenerationPdf() == null
                ? (fiche.getFichePdf() != null
                    ? StatutGenerationPdf.TERMINEE
                    : StatutGenerationPdf.ECHEC)
                : fiche.getStatutGenerationPdf();
    }
}
