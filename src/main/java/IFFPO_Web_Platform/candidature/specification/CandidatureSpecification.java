package IFFPO_Web_Platform.candidature.specification;

import IFFPO_Web_Platform.candidature.domain.Candidature;
import IFFPO_Web_Platform.candidature.domain.StatutCandidature;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public class CandidatureSpecification {

    public static Specification<Candidature> avecFiltres(Long sessionId, StatutCandidature statut,
                                                         Long filiereId, Long specialiteId){
        return avecFiltres(sessionId, statut, filiereId, specialiteId, null);
    }

    public static Specification<Candidature> avecFiltres(Long sessionId, StatutCandidature statut,
                                                         Long filiereId, Long specialiteId, String recherche){

        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (sessionId != null){
                predicates.add(cb.equal(root.get("sessionCandidature").get("id"), sessionId));
            }
            if (statut != null){
                predicates.add(cb.equal(root.get("statutCandidature"), statut));
            }

            if (specialiteId != null){
                predicates.add(cb.equal(root.get("specialite").get("id"), specialiteId));
            }
            if (filiereId != null){
                predicates.add(cb.equal(root.get("specialite").get("filiere").get("id"), filiereId));
            }

            if (recherche != null && !recherche.isBlank()) {
                String terme = "%" + recherche.trim().toLowerCase() + "%";
                var utilisateur = root.join("utilisateur");
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("reference")), terme),
                        cb.like(cb.lower(utilisateur.get("email")), terme),
                        cb.like(cb.lower(utilisateur.get("nom")), terme),
                        cb.like(cb.lower(utilisateur.get("prenom")), terme)
                ));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
