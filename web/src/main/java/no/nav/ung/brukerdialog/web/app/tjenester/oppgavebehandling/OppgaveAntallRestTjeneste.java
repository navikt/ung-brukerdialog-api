package no.nav.ung.brukerdialog.web.app.tjenester.oppgavebehandling;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import no.nav.k9.felles.sikkerhet.abac.BeskyttetRessurs;
import no.nav.k9.felles.sikkerhet.abac.BeskyttetRessursActionType;
import no.nav.k9.felles.sikkerhet.abac.BeskyttetRessursResourceType;
import no.nav.k9.felles.sikkerhet.abac.TilpassetAbacAttributt;
import no.nav.ung.brukerdialog.kontrakt.oppgaver.OppgaveStatus;
import no.nav.ung.brukerdialog.kontrakt.oppgaver.OppgaveType;
import no.nav.ung.brukerdialog.kontrakt.oppgaver.OppgaveYtelsetype;
import no.nav.ung.brukerdialog.oppgave.BrukerdialogOppgaveRepository;
import no.nav.ung.brukerdialog.web.server.abac.AbacAttributtEmptySupplier;

@Path("/forvaltning/oppgave/antall")
@ApplicationScoped
@Transactional
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Forvaltning")
public class OppgaveAntallRestTjeneste {

    private BrukerdialogOppgaveRepository repository;

    public OppgaveAntallRestTjeneste() {
        // CDI proxy
    }

    @Inject
    public OppgaveAntallRestTjeneste(BrukerdialogOppgaveRepository repository) {
        this.repository = repository;
    }

    @GET
    @Operation(
        summary = "Hent antall oppgaver",
        description = "Teller oppgaver på tvers av personer for valgt type, status og ytelse. " +
            "Alle filtre er obligatoriske. Returnerer 0 ved ingen treff. Krever driftstilgang."
    )
    @ApiResponse(responseCode = "200", description = "Antall oppgaver som matcher alle filtrene",
        content = @Content(schema = @Schema(implementation = Long.class)))
    @BeskyttetRessurs(action = BeskyttetRessursActionType.READ, resource = BeskyttetRessursResourceType.DRIFT)
    public long hentAntallOppgaver(
        @Valid @NotNull
        @QueryParam("type")
        @Parameter(description = "Oppgavetype", required = true)
        @TilpassetAbacAttributt(supplierClass = AbacAttributtEmptySupplier.class)
        OppgaveType type,
        @Valid @NotNull
        @QueryParam("status")
        @Parameter(description = "Oppgavestatus", required = true)
        @TilpassetAbacAttributt(supplierClass = AbacAttributtEmptySupplier.class)
        OppgaveStatus status,
        @Valid @NotNull
        @QueryParam("ytelsetype")
        @Parameter(description = "Ytelsen oppgavene gjelder", required = true)
        @TilpassetAbacAttributt(supplierClass = AbacAttributtEmptySupplier.class)
        OppgaveYtelsetype ytelsetype) {
        return repository.tellOppgaver(type, status, ytelsetype);
    }
}
