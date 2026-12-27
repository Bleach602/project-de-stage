package IFFPO_Web_Platform.inscription.dto;

public record CalendrierInscriptionDTO(
        boolean inscriptionsOuvertes,
        String messageStatut,
        String prefixDate,
        String dateReference,
        String statutBadge,
        long joursRestants,
        String dateProchaineRentree
) {
}
