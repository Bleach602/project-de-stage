package IFFPO_Web_Platform.utilisateur.dto;

import IFFPO_Web_Platform.utilisateur.domain.StatutCompte;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserUpdateDTO {

    private Long id;

    @NotBlank(message = "Le nom est obligatoire")
    private String nom;

    @NotBlank @NotBlank(message = "Le prenom est obligatoire")
    private String prenom;

    @NotBlank   @NotBlank(message = "Le contact est obligatoire")
    private String telephone;

    @Email(message = "Entrer un format d'email valide !!!")
    private String email;

    private String motDePasse;

    private Long roleId;

    private StatutCompte statutCompte;


}
