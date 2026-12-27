package IFFPO_Web_Platform.paiement.dto;


import IFFPO_Web_Platform.paiement.domain.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class PaymentStatusResponse

{
    private String reference;

    private PaymentStatus status;
}
