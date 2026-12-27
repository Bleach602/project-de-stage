package IFFPO_Web_Platform.formation.controller;

import IFFPO_Web_Platform.audit.service.AuditService;
import IFFPO_Web_Platform.formation.dto.FiliereDTO;
import IFFPO_Web_Platform.formation.dto.SpecialiteDTO;
import IFFPO_Web_Platform.formation.service.FiliereService;
import IFFPO_Web_Platform.formation.service.SpecialiteService;
import org.springframework.security.core.Authentication;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/dashboard/filieres")
@PreAuthorize("hasAuthority('PERM_GESTION_FILIERE')")
public class FiliereController {

    private final FiliereService filiereService;
    private final SpecialiteService specialiteService;
    private final AuditService auditService;

    public FiliereController(FiliereService filiereService, SpecialiteService specialiteService, AuditService auditService) {
        this.filiereService = filiereService;
        this.specialiteService = specialiteService;
        this.auditService = auditService;
    }

    @GetMapping
    public String listeFiliere(@RequestParam(value = "filiereId", required = false)
                                   Long filiereId, Model model){

        List<FiliereDTO> filiereDTOS = filiereService.toutesFilieres();
        model.addAttribute("filieres", filiereDTOS);

        //DTOs VIDE POUR LES DEUX MODALS
        if (!model.containsAttribute("filiereDTO")){
            model.addAttribute("filiereDTO", new FiliereDTO());
        }

        if (!model.containsAttribute("specialiteDTO")){
            model.addAttribute("specialiteDTO", new SpecialiteDTO());
        }

        //RECHARGE DU PANNEAU DE DROITE SI ID PRESENT DANS L'URL
        if (filiereId != null){
            try {

                FiliereDTO filiereSelect = filiereService.trouverParId(filiereId);
                model.addAttribute("filiereSelectionnee", filiereSelect);

                List<SpecialiteDTO> specialites = specialiteService.recupererParFiliere(filiereId);
                model.addAttribute("specialites", specialites);

            } catch (RuntimeException e) {
                //Si l'Id est invalide, panneau vide sans faire planter la page
            }
        }

        return "admin/filiere/liste";
    }


    @PostMapping("/creer")
    public String creerFiliere(@Valid @ModelAttribute("filiereDTO") FiliereDTO filiereDTO,
                               BindingResult bindingResult, Model model, Authentication authentication,
                               RedirectAttributes redirectAttributes){

        if (bindingResult.hasErrors()){
            String message = bindingResult.getFieldError() != null
                    ? bindingResult.getFieldError().getDefaultMessage()
                    : "Les informations de la filière sont invalides.";
            redirectAttributes.addFlashAttribute("errorMessage", message);
            return "redirect:/dashboard/filieres";
        }

        try {
            FiliereDTO filiereCreee = filiereService.creerFiliere(filiereDTO);
            auditService.enregistrer(authentication, "STRUCTURE", "Création d'une filière",
                    filiereCreee.getNom(), filiereCreee.getId());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Filière créée avec succès !");
        } catch (RuntimeException e){
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }

        return "redirect:/dashboard/filieres";
    }

    @GetMapping("/modifier/{id}")
    public String showFormUpdate(@PathVariable("id") Long id, Model model){
        try {
            FiliereDTO filiereDTO = filiereService.trouverParId(id);
            model.addAttribute("filiereDTO", filiereDTO);
            model.addAttribute("filiereId", id);
        } catch (Exception e) {
            return "redirect:/dashboard/filieres";
        }

        return "redirect:/dashboard/filieres?filiereId=" + id;
    }

    @PostMapping("/modifier")
    public String modifierFiliere(@Valid @ModelAttribute("filiereDTO") FiliereDTO filiereDTO,
                                  BindingResult result,
                                  RedirectAttributes redirectAttributes) {

        if (result.hasErrors()){
            redirectAttributes.addFlashAttribute("errorMessage", "Les informations de la filière sont invalides.");
            return "redirect:/dashboard/filieres?filiereId=" + filiereDTO.getId();
        }

        try {
            filiereService.modifierFiliere(filiereDTO.getId(), filiereDTO);
            redirectAttributes.addFlashAttribute("successMessage", "Filière modifiée avec succès !");
            return "redirect:/dashboard/filieres?filiereId=" + filiereDTO.getId();

        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }

        return "redirect:/dashboard/filieres?filiereId=" + filiereDTO.getId();
    }

    //BASCULER LE STATUT DE LA FILIERE
    @PostMapping("/{id}/changer-statut")
    public String changeStatut(@PathVariable("id") Long id,
                               RedirectAttributes redirectAttributes){

        try {
            filiereService.changerStatut(id);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Le statut de la filière a été mis à jour !");

        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    e.getMessage());
        }

        return "redirect:/dashboard/filieres";
    }

    //DELETE FILIERE
    @PostMapping("/{id}/supprimer")
    public String deleteFiliere(@PathVariable("id") Long id,
                                RedirectAttributes redirectAttributes){

        try {
            filiereService.supprimer(id);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Cette filière et ses spécialités ont été supprimées.");
        } catch (DataIntegrityViolationException e) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Impossible de supprimer cette filière car elle est " +
                            " associée à une ou plusieurs sessions de candidature.");
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    e.getMessage());
        }

        return "redirect:/dashboard/filieres";
    }
}
