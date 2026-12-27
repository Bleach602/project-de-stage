package IFFPO_Web_Platform.utilisateur.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserCreateDTO {

    @NotBlank(message = "Le nom est obligatoire !")
    private String nom;

    @NotBlank(message = "Le prenom est obligatoire !")
    private String prenom;

    @NotBlank(message = "Le contact doit être un numero whatsApp actif et ne peut pas être null !")
    @Size(min = 9, max = 9, message = "Format requis  6XX XX XX XX . Pas d'indicatif du pays !")
    private String telephone;

    @Email(message = "L'email ne peut être null , veuillez rentrer un format correct !")
    private String email;

    @NotBlank
    @Size(min = 8, message = "Le mot de passe doit contenir au moins 8 carractères!")
    private String motDePasse;

    private Long roleId;


}
