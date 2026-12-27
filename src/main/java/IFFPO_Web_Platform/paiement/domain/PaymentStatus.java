package IFFPO_Web_Platform.paiement.domain;

public enum PaymentStatus {
    PENDING,      // Paiement initié
    SUCCESS,      // Paiement effectué
    FAILED,       // Paiement échoué
    CANCELLED,    // Paiement annulé
    EXPIRED       // Paiement expiré
}
