package IFFPO_Web_Platform.service.implementation;

import IFFPO_Web_Platform.entity.enums.StatutCompte;
import IFFPO_Web_Platform.repository.UtilisateurRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class LoginAttemptService {

    private static final int LIMITE_TENTATIVES = 3;

    private final UtilisateurRepository utilisateurRepository;

    public LoginAttemptService(UtilisateurRepository utilisateurRepository) {
        this.utilisateurRepository = utilisateurRepository;
    }

    /**
     * Enregistre un échec de manière atomique.
     * Au troisième échec, le statut du compte passe à BLOQUE.
     */
    @Transactional
    public void enregistrerEchec(String identifiant) {
        if (!StringUtils.hasText(identifiant)) {
            return;
        }

        utilisateurRepository.enregistrerEchecConnexion(
                identifiant.trim(),
                LIMITE_TENTATIVES,
                StatutCompte.ACTIF,
                StatutCompte.BLOQUE
        );
    }

    /**
     * Réinitialise le compteur uniquement pour le compte actif authentifié.
     */
    @Transactional
    public void reinitialiserApresSucces(String email) {
        if (!StringUtils.hasText(email)) {
            return;
        }

        utilisateurRepository.reinitialiserEchecsConnexion(
                email.trim(),
                StatutCompte.ACTIF
        );
    }
}