package IFFPO_Web_Platform.utilisateur.service;

import IFFPO_Web_Platform.utilisateur.dto.InscriptionDTO;
import IFFPO_Web_Platform.utilisateur.domain.Utilisateur;

public interface AuthService {

    Utilisateur inscrire(InscriptionDTO inscriptionDTO);
    Utilisateur UpdateProfile(InscriptionDTO inscriptionDTO, String email);

}
