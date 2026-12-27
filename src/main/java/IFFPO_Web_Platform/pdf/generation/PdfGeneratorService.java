package IFFPO_Web_Platform.pdf.generation;


import IFFPO_Web_Platform.inscription.domain.FicheInscription;
import IFFPO_Web_Platform.utilisateur.domain.Utilisateur;
import IFFPO_Web_Platform.inscription.domain.FicheInscription;
import IFFPO_Web_Platform.utilisateur.domain.Utilisateur;
import jakarta.servlet.http.HttpServletResponse;

public interface PdfGeneratorService {

    /**
     * Génère le PDF officiel de la fiche
     * et l'enregistre sur le disque.
     */
    void genererPdf(FicheInscription fiche);

    /**
     * Télécharge le PDF déjà généré.
     */
    void telechargerPdf(Utilisateur utilisateur,
                        HttpServletResponse response);

    // ============================================================
    // GÉNÉRATION DU PDF
    // ============================================================

}
