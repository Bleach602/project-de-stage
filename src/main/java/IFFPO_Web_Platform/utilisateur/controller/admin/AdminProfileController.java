package IFFPO_Web_Platform.utilisateur.controller.admin;
import IFFPO_Web_Platform.security.config.CustomUserDetails;
import IFFPO_Web_Platform.utilisateur.domain.Utilisateur;
import IFFPO_Web_Platform.utilisateur.repository.UtilisateurRepository;
import IFFPO_Web_Platform.audit.service.AuditService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.regex.Pattern;
@Controller @RequestMapping("/dashboard/profil") @PreAuthorize("hasAuthority('PERM_MODIFIER_PROFIL')")
public class AdminProfileController {
 private static final Pattern EMAIL=Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
 private final UtilisateurRepository users; private final PasswordEncoder encoder; private final AuditService auditService;
 public AdminProfileController(UtilisateurRepository users,PasswordEncoder encoder,AuditService auditService){this.users=users;this.encoder=encoder;this.auditService=auditService;}
 @PostMapping public String update(Authentication auth,@RequestParam String nom,@RequestParam String prenom,@RequestParam String email,@RequestParam String telephone,
 @RequestParam(required=false,defaultValue="") String motDePasseActuel,@RequestParam(required=false,defaultValue="") String nouveauMotDePasse,
 @RequestParam(required=false,defaultValue="") String confirmationMotDePasse,RedirectAttributes flash){
  if(auth==null||!(auth.getPrincipal() instanceof CustomUserDetails principal))return "redirect:/login";
  Utilisateur u=users.findById(principal.getUtilisateur().getId()).orElseThrow();
  String n=nom.trim(),p=prenom.trim(),e=email.trim().toLowerCase(),t=telephone.trim();
  if(n.isBlank()||p.isBlank()||t.isBlank()||!EMAIL.matcher(e).matches()){flash.addFlashAttribute("profileError","Vérifiez les champs obligatoires et le format de l'adresse e-mail.");return "redirect:/admin/dashboard";}
  if(!e.equalsIgnoreCase(u.getEmail())&&users.findByEmail(e).filter(other->!other.getId().equals(u.getId())).isPresent()){flash.addFlashAttribute("profileError","Cette adresse e-mail est déjà utilisée.");return "redirect:/admin/dashboard";}
  boolean wantsPassword=!motDePasseActuel.isBlank()||!nouveauMotDePasse.isBlank()||!confirmationMotDePasse.isBlank();
  if(wantsPassword){
   if(motDePasseActuel.isBlank()||!encoder.matches(motDePasseActuel,u.getMotDePasse())){flash.addFlashAttribute("profileError","Le mot de passe actuel est incorrect.");return "redirect:/admin/dashboard";}
   if(nouveauMotDePasse.length()<8||!nouveauMotDePasse.equals(confirmationMotDePasse)){flash.addFlashAttribute("profileError","Le nouveau mot de passe doit contenir au moins 8 caractères et les deux saisies doivent correspondre.");return "redirect:/admin/dashboard";}
   u.setMotDePasse(encoder.encode(nouveauMotDePasse));
  }
  u.setNom(n);u.setPrenom(p);u.setEmail(e);u.setTelephone(t);users.save(u);
  auditService.enregistrer(auth, "UTILISATEUR", "Modification du profil administrateur", "Profil de " + p + " " + n, u.getId());
  CustomUserDetails updated=new CustomUserDetails(u);
  UsernamePasswordAuthenticationToken token=new UsernamePasswordAuthenticationToken(updated,auth.getCredentials(),updated.getAuthorities());token.setDetails(auth.getDetails());
  SecurityContextHolder.getContext().setAuthentication(token);flash.addFlashAttribute("profileSuccess","Votre profil a été mis à jour.");return "redirect:/admin/dashboard";
 }
}