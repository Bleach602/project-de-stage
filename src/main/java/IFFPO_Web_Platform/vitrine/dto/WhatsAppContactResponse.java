package IFFPO_Web_Platform.vitrine.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class WhatsAppContactResponse {
    private String nom;
    private String prenom;
    private String telephone;
    private String whatsappUrl;
}
