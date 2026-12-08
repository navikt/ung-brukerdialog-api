package no.nav.ung.brukerdialog;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class EksternVarslingTidsvinduTest {

    @ParameterizedTest(name = "{0} Oslo -> {1}")
    @CsvSource({
        // Vinter (UTC+1)
        "2026-12-08T00:15,                2026-12-08T06:00:00Z",
        "2026-12-08T06:59:59.999999999,   2026-12-08T06:00:00Z",
        "2026-12-08T07:00,",
        "2026-12-08T12:00,",
        "2026-12-08T22:59:59.999999999,",
        "2026-12-08T23:00,                2026-12-09T06:00:00Z",
        "2026-12-08T23:30,                2026-12-09T06:00:00Z",
        // Sommer (UTC+2)
        "2026-06-15T06:00,                2026-06-15T05:00:00Z",
        "2026-06-15T23:15,                2026-06-16T05:00:00Z",
        // Overgang til sommertid 29.03 og til vintertid 25.10: kl. 07 lokal tid gjelder for den nye offseten
        "2026-03-29T01:30,                2026-03-29T05:00:00Z",
        "2026-03-28T23:30,                2026-03-29T05:00:00Z",
        "2026-10-24T23:30,                2026-10-25T06:00:00Z",
        // Årsskifte
        "2026-12-31T23:30,                2027-01-01T06:00:00Z",
    })
    void utsetter_ekstern_varsling_utenfor_07_til_23_norsk_tid(LocalDateTime lokalNå, String forventet) {
        var resultat = EksternVarslingTidsvindu.utsettSendingTil(lokalNå.atZone(EksternVarslingTidsvindu.SONE));

        if (forventet == null) {
            assertThat(resultat).isEmpty();
        } else {
            assertThat(resultat).contains(ZonedDateTime.parse(forventet));
        }
    }

    @ParameterizedTest(name = "{0} UTC -> {1}")
    @CsvSource({
        "2026-12-08T05:30,                2026-12-08T06:00:00Z",
        "2026-12-08T06:30,",
        "2026-12-08T21:30,",
        "2026-12-08T22:30,                2026-12-09T06:00:00Z",
    })
    void vurderer_klokkeslett_i_norsk_tid_uavhengig_av_tidssone_på_input(LocalDateTime utcNå, String forventet) {
        var resultat = EksternVarslingTidsvindu.utsettSendingTil(utcNå.atZone(ZoneOffset.UTC));

        if (forventet == null) {
            assertThat(resultat).isEmpty();
        } else {
            assertThat(resultat).contains(ZonedDateTime.parse(forventet));
        }
    }
}
