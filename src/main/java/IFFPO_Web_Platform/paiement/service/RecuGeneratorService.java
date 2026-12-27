package IFFPO_Web_Platform.paiement.service;

import IFFPO_Web_Platform.paiement.domain.Paiement;
import IFFPO_Web_Platform.paiement.domain.Recu;
import org.springframework.core.io.Resource;

public interface RecuGeneratorService {

    /**
     * Génère le reçu PDF d'un paiement.
     *
     * @param paiement paiement validé
     * @return reçu enregistré
     */
    Recu genererRecu(Paiement paiement);

    void save(Recu recu);

    Recu GetById(Long id, String email);

    /**
     * Télécharge le reçu de paiement
     * du candidat connecté.
     *
     * @param email email du candidat
     * @return Resource PDF
     */
    Resource telechargerRecu(String email);


    byte[] telechargerRecuParId(Long id, String email);
    String urlPresigneeRecuParId(Long id, String email);
}
