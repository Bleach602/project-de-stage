package IFFPO_Web_Platform.service.implementation;

import IFFPO_Web_Platform.entity.Candidature;
import IFFPO_Web_Platform.entity.Specialite;
import IFFPO_Web_Platform.repository.CandidatureRepository;
import IFFPO_Web_Platform.repository.SpecialiteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.time.LocalDate;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class ReferenceGeneratorCandidature {

    private final CandidatureRepository candidatureRepository;
    private final SpecialiteRepository specialiteRepository;

    /**
     * Génère une référence séquentielle par spécialité et année civile.
     * Le verrou pessimiste sur la spécialité sérialise les dépôts simultanés
     * visant cette même spécialité.
     *
     * Exemple : CAND-2026_INFORMATIQUE_0001
     */
    public String generateReference(Specialite specialite, LocalDate dateCandidature) {
        if (specialite == null || specialite.getId() == null) {
            throw new IllegalArgumentException("La spécialité doit être persistée pour générer une référence.");
        }
        if (dateCandidature == null) {
            throw new IllegalArgumentException("La date de candidature est obligatoire pour générer une référence.");
        }

        Specialite specialiteVerrouillee = specialiteRepository.findByIdForUpdate(specialite.getId())
                .orElseThrow(() -> new IllegalStateException("Spécialité introuvable pour générer la référence."));

        String prefix = "CAND-" + dateCandidature.getYear()
                + "_" + normaliserSpecialite(specialiteVerrouillee.getNom()) + "_";

        int dernierNumero = candidatureRepository
                .findTopByReferenceStartingWithOrderByReferenceDesc(prefix)
                .map(Candidature::getReference)
                .map(reference -> extraireNumero(reference, prefix))
                .orElse(0);

        return prefix + String.format(Locale.ROOT, "%04d", Math.addExact(dernierNumero, 1));
    }

    private int extraireNumero(String reference, String prefix) {
        try {
            return Integer.parseInt(reference.substring(prefix.length()));
        } catch (RuntimeException exception) {
            throw new IllegalStateException("Une référence existante ne respecte pas le format attendu : " + reference,
                    exception);
        }
    }

    private String normaliserSpecialite(String nom) {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom de la spécialité est obligatoire pour générer une référence.");
        }

        String sansAccents = Normalizer.normalize(nom, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");

        String slug = sansAccents.toUpperCase(Locale.ROOT)
                .replaceAll("[^A-Z0-9-]+", "_")
                .replaceAll("_+", "_")
                .replaceAll("^_|_$", "");

        if (slug.isBlank()) {
            throw new IllegalArgumentException("Le nom de la spécialité ne permet pas de générer une référence.");
        }
        return slug;
    }
}
