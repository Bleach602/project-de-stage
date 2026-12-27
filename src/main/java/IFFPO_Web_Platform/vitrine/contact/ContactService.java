package IFFPO_Web_Platform.vitrine.contact;

import IFFPO_Web_Platform.vitrine.dto.ContactRequest;
import IFFPO_Web_Platform.vitrine.dto.WhatsAppContactResponse;
import java.util.List;

public interface ContactService {
    List<WhatsAppContactResponse> preparerMessagesWhatsApp(ContactRequest request);
}
