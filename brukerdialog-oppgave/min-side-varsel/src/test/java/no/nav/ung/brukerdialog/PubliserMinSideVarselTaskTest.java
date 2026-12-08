package no.nav.ung.brukerdialog;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PubliserMinSideVarselTaskTest {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final String OPPGAVE_REFERANSE = UUID.randomUUID().toString();

    @Test
    void utsetter_ekstern_varsling_til_kl_08_når_varselet_sendes_før_kl_08() throws Exception {
        JsonNode varsel = byggVarsel(LocalDateTime.of(2026, 12, 8, 6, 30));

        JsonNode utsettSendingTil = varsel.path("eksternVarsling").path("utsettSendingTil");
        assertThat(utsettSendingTil.isTextual()).isTrue();
        assertThat(ZonedDateTime.parse(utsettSendingTil.asText()).toInstant())
            .isEqualTo(Instant.parse("2026-12-08T07:00:00Z"));
    }

    @Test
    void sender_ekstern_varsling_med_en_gang_innenfor_tidsvinduet() throws Exception {
        JsonNode varsel = byggVarsel(LocalDateTime.of(2026, 12, 8, 12, 0));

        assertThat(varsel.path("eksternVarsling").has("utsettSendingTil")).isFalse();
        assertThat(varsel.path("type").asText()).isEqualTo("oppgave");
        assertThat(varsel.path("varselId").asText()).isEqualTo(OPPGAVE_REFERANSE);
        assertThat(varsel.path("ident").asText()).isEqualTo("12345678910");
        assertThat(varsel.path("sensitivitet").asText()).isEqualTo("high");
        assertThat(varsel.path("link").asText()).isEqualTo("https://www.nav.no/ungdomsprogram");
        assertThat(varsel.path("tekster").get(0).path("tekst").asText()).isEqualTo("Du har fått en oppgave");
        assertThat(varsel.path("eksternVarsling").path("prefererteKanaler").get(0).asText()).isEqualTo("SMS");
        assertThat(varsel.path("produsent").path("appnavn").asText()).isEqualTo("ung-brukerdialog-api");
    }

    private static JsonNode byggVarsel(LocalDateTime lokalNå) throws Exception {
        String json = PubliserMinSideVarselTask.byggOpprettVarselJson(
            OPPGAVE_REFERANSE,
            "12345678910",
            "Du har fått en oppgave",
            "https://www.nav.no/ungdomsprogram",
            "dev-gcp", "k9saksbehandling", "ung-brukerdialog-api",
            lokalNå.atZone(EksternVarslingTidsvindu.SONE)
        );
        return OBJECT_MAPPER.readTree(json);
    }
}
