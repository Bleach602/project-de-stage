package IFFPO_Web_Platform.candidature.service;

import IFFPO_Web_Platform.utilisateur.domain.Utilisateur;
import org.springframework.stereotype.Service;

import java.util.List;


public interface CandidatService {

    List<Utilisateur> findAll();
    Utilisateur findByEmail(String email);

}
