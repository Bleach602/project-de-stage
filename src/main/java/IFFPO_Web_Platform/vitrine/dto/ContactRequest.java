package IFFPO_Web_Platform.vitrine.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ContactRequest {
    private String nom;
    private String prenom;
    private String email;
    private String objet;
    private String filiere;
    private String message;
}
