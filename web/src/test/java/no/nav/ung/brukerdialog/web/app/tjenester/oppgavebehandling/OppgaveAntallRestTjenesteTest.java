package no.nav.ung.brukerdialog.web.app.tjenester.oppgavebehandling;

import io.swagger.v3.jaxrs2.Reader;
import io.swagger.v3.oas.models.OpenAPI;
import jakarta.validation.Validation;
import no.nav.k9.felles.sikkerhet.abac.BeskyttetRessurs;
import no.nav.k9.felles.sikkerhet.abac.BeskyttetRessursActionType;
import no.nav.k9.felles.sikkerhet.abac.BeskyttetRessursResourceType;
import no.nav.ung.brukerdialog.kontrakt.oppgaver.OppgaveStatus;
import no.nav.ung.brukerdialog.kontrakt.oppgaver.OppgaveType;
import no.nav.ung.brukerdialog.kontrakt.oppgaver.OppgaveYtelsetype;
import no.nav.ung.brukerdialog.oppgave.BrukerdialogOppgaveRepository;
import no.nav.ung.brukerdialog.web.app.tjenester.InternRestClasses;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.lang.reflect.Method;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OppgaveAntallRestTjenesteTest {

    private final BrukerdialogOppgaveRepository repository = mock(BrukerdialogOppgaveRepository.class);
    private final OppgaveAntallRestTjeneste tjeneste = new OppgaveAntallRestTjeneste(repository);

    @ParameterizedTest
    @ValueSource(longs = {0, 42, 3_000_000_000L})
    void skal_returnere_antallet_for_valgte_filtre(long antall) {
        when(repository.tellOppgaver(OppgaveType.RAPPORTER_INNTEKT, OppgaveStatus.ULØST, OppgaveYtelsetype.UNGDOMSYTELSE))
            .thenReturn(antall);

        assertThat(tjeneste.hentAntallOppgaver(OppgaveType.RAPPORTER_INNTEKT, OppgaveStatus.ULØST, OppgaveYtelsetype.UNGDOMSYTELSE))
            .isEqualTo(antall);
        verify(repository).tellOppgaver(OppgaveType.RAPPORTER_INNTEKT, OppgaveStatus.ULØST, OppgaveYtelsetype.UNGDOMSYTELSE);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2})
    void skal_kreve_hvert_filter(int manglendeFilter) throws NoSuchMethodException {
        Object[] parametre = {OppgaveType.SØK_YTELSE, OppgaveStatus.ULØST, OppgaveYtelsetype.AKTIVITETSPENGER};
        parametre[manglendeFilter] = null;

        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var brudd = factory.getValidator().forExecutables().validateParameters(tjeneste, hentMetode(), parametre);
            assertThat(brudd).hasSize(1);
        }
    }

    @Test
    void skal_kreve_driftstilgang_for_lesing() throws NoSuchMethodException {
        var beskyttelse = hentMetode().getAnnotation(BeskyttetRessurs.class);

        assertThat(beskyttelse.action()).isEqualTo(BeskyttetRessursActionType.READ);
        assertThat(beskyttelse.resource()).isEqualTo(BeskyttetRessursResourceType.DRIFT);
    }

    @Test
    void skal_vise_obligatoriske_enumfiltre_og_antall_i_swagger() {
        assertThat(new InternRestClasses().getRestClasses()).contains(OppgaveAntallRestTjeneste.class);
        var openApi = new Reader(new OpenAPI()).read(OppgaveAntallRestTjeneste.class);
        var operasjon = openApi.getPaths().get("/forvaltning/oppgave/antall").getGet();

        assertThat(operasjon.getParameters()).extracting("name").containsExactly("type", "status", "ytelsetype");
        assertThat(operasjon.getParameters()).allSatisfy(parameter -> {
            assertThat(parameter.getRequired()).isTrue();
            assertThat(parameter.getIn()).isEqualTo("query");
        });
        assertThat(operasjon.getParameters().get(0).getSchema().getEnum())
            .containsExactlyElementsOf(Arrays.stream(OppgaveType.values()).map(Enum::name).toList());
        assertThat(operasjon.getParameters().get(1).getSchema().getEnum())
            .containsExactlyElementsOf(Arrays.stream(OppgaveStatus.values()).map(Enum::name).toList());
        assertThat(operasjon.getParameters().get(2).getSchema().getEnum())
            .containsExactlyElementsOf(Arrays.stream(OppgaveYtelsetype.values()).map(Enum::name).toList());
        var svar = operasjon.getResponses().get("200").getContent().get("application/json").getSchema();
        assertThat(svar.getType()).isEqualTo("integer");
        assertThat(svar.getFormat()).isEqualTo("int64");
    }

    private static Method hentMetode() throws NoSuchMethodException {
        return OppgaveAntallRestTjeneste.class.getMethod("hentAntallOppgaver", OppgaveType.class, OppgaveStatus.class, OppgaveYtelsetype.class);
    }
}
