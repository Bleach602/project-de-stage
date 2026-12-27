package IFFPO_Web_Platform.inscription.service;

import IFFPO_Web_Platform.inscription.dto.CalendrierInscriptionDTO;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Calendrier annuel des pré-inscriptions de l'IFP-PO.
 *
 * Les inscriptions ouvrent le 1er août et ferment le 31 octobre.
 * La rentrée débute le deuxième lundi du mois de septembre.
 */
@Service
public class CalendrierInscriptionService {

    private static final ZoneId ZONE_INSTITUT = ZoneId.of("Africa/Douala");
    private static final DateTimeFormatter FORMAT_DATE =
            DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale.FRENCH);

    public CalendrierInscriptionDTO calculer() {
        LocalDate aujourdHui = LocalDate.now(ZONE_INSTITUT);
        int anneeSession = aujourdHui.getYear();

        LocalDate ouverture = LocalDate.of(anneeSession, 8, 1);
        LocalDate cloture = LocalDate.of(anneeSession, 10, 31);

        if (aujourdHui.isAfter(cloture)) {
            anneeSession++;
            ouverture = LocalDate.of(anneeSession, 8, 1);
            cloture = LocalDate.of(anneeSession, 10, 31);
        }

        LocalDate rentree = LocalDate.of(anneeSession, 9, 1)
                .with(TemporalAdjusters.dayOfWeekInMonth(2, DayOfWeek.MONDAY));

        boolean ouverte = !aujourdHui.isBefore(ouverture)
                && !aujourdHui.isAfter(cloture);

        LocalDate dateReference = ouverte ? cloture : ouverture;
        String message = ouverte
                ? "Inscriptions ouvertes"
                : "Inscriptions fermées";
        String prefixe = ouverte
                ? "Clôture des inscriptions le"
                : "Ouverture des inscriptions le";
        String statut = ouverte ? "Ouvert" : "Fermé";

        return new CalendrierInscriptionDTO(
                ouverte,
                message,
                prefixe,
                FORMAT_DATE.format(dateReference),
                statut,
                Math.max(0, ChronoUnit.DAYS.between(aujourdHui, dateReference)),
                FORMAT_DATE.format(rentree)
        );
    }
}
