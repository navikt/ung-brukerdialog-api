package no.nav.ung.brukerdialog;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Optional;

/**
 * Ekstern varsling (SMS/e-post) skal bare sendes mellom kl. 08:00 og 20:00 norsk tid. Varselet på Min side
 * publiseres uansett med en gang - det er kun den eksterne varslingen som utsettes, via tms sin
 * {@code utsettSendingTil}. Inaktiveres varselet før tidspunktet, sendes ingen ekstern varsling.
 */
final class EksternVarslingTidsvindu {

    static final ZoneId SONE = ZoneId.of("Europe/Oslo");
    static final LocalTime FRA = LocalTime.of(8, 0);
    static final LocalTime TIL = LocalTime.of(20, 0);

    private EksternVarslingTidsvindu() {
    }

    /**
     * @return tidligste tidspunkt (UTC) ekstern varsling kan sendes, eller tom hvis {@code nå} er innenfor vinduet
     */
    static Optional<ZonedDateTime> utsettSendingTil(ZonedDateTime nå) {
        ZonedDateTime lokalNå = nå.withZoneSameInstant(SONE);
        LocalTime klokkeslett = lokalNå.toLocalTime();
        if (klokkeslett.isBefore(FRA)) {
            return Optional.of(vindusstart(lokalNå.toLocalDate()));
        }
        if (!klokkeslett.isBefore(TIL)) {
            return Optional.of(vindusstart(lokalNå.toLocalDate().plusDays(1)));
        }
        return Optional.empty();
    }

    private static ZonedDateTime vindusstart(LocalDate dato) {
        return ZonedDateTime.of(dato, FRA, SONE).withZoneSameInstant(ZoneOffset.UTC);
    }
}
