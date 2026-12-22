package no.nav.ung.brukerdialog.oppgave;

import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import no.nav.k9.felles.testutilities.cdi.CdiAwareExtension;
import no.nav.ung.brukerdialog.db.util.JpaExtension;
import no.nav.ung.brukerdialog.kontrakt.oppgaver.OppgaveStatus;
import no.nav.ung.brukerdialog.kontrakt.oppgaver.OppgaveType;
import no.nav.ung.brukerdialog.kontrakt.oppgaver.OppgaveYtelsetype;
import no.nav.ung.brukerdialog.kontrakt.oppgaver.typer.kontrollerregisterinntekt.YtelseType;
import no.nav.ung.brukerdialog.oppgave.typer.OppgaveDataEntitet;
import no.nav.ung.brukerdialog.oppgave.typer.oppgave.søkytelse.SøkYtelseOppgaveDataEntitet;
import no.nav.ung.brukerdialog.oppgave.typer.varsel.typer.kontrollerregisterinntekt.KontrollerRegisterinntektOppgaveDataEntitet;
import no.nav.ung.brukerdialog.oppgave.typer.varsel.typer.opphorvedmaksdato.BekreftOpphorVedMaksdatoOppgaveDataEntitet;
import no.nav.ung.brukerdialog.typer.AktørId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tester for BrukerdialogOppgaveRepository.
 */
@ExtendWith(CdiAwareExtension.class)
@ExtendWith(JpaExtension.class)
class BrukerdialogOppgaveRepositoryTest {

    @Inject
    private EntityManager entityManager;

    @Inject
    private BrukerdialogOppgaveRepository repository;

    private AktørId aktørId;

    @BeforeEach
    void setUp() {
        aktørId = new AktørId("1234567890123");
    }

    @Test
    void skal_persistere_og_hente_oppgave() {
        // Arrange
        UUID oppgaveReferanse = UUID.randomUUID();
        LocalDate fomDato = LocalDate.of(2026, 2, 1);

        BrukerdialogOppgaveEntitet oppgave = new BrukerdialogOppgaveEntitet(
            oppgaveReferanse,
            OppgaveType.SØK_YTELSE,
            aktørId,
            OppgaveYtelsetype.UNGDOMSYTELSE,
            null
        );

        // Act
        var oppgaveData = new SøkYtelseOppgaveDataEntitet(fomDato);
        oppgave.setOppgaveData(oppgaveData);
        repository.lagre(oppgave);
        entityManager.flush();
        entityManager.clear();

        // Assert
        Optional<BrukerdialogOppgaveEntitet> hentetOppgave = repository.hentOppgaveForOppgavereferanse(oppgaveReferanse, aktørId);

        assertThat(hentetOppgave).isPresent();
        assertThat(hentetOppgave.get().getOppgavereferanse()).isEqualTo(oppgaveReferanse);
        assertThat(hentetOppgave.get().getOppgaveType()).isEqualTo(OppgaveType.SØK_YTELSE);
        assertThat(hentetOppgave.get().getAktørId()).isEqualTo(aktørId);
        assertThat(hentetOppgave.get().getStatus()).isEqualTo(OppgaveStatus.ULØST);
        assertThat(hentetOppgave.get().getOppgaveData()).isInstanceOf(SøkYtelseOppgaveDataEntitet.class);
    }



    @Test
    void skal_hente_alle_oppgaver_for_aktør() {
        // Arrange
        opprettOppgave(aktørId, OppgaveType.SØK_YTELSE, lagSøkYtelseOppgaveData());
        opprettOppgave(aktørId, OppgaveType.BEKREFT_AVVIK_REGISTERINNTEKT, lagKontrollerInntektOppgaveData());
        opprettOppgave(new AktørId("9876543210987"), OppgaveType.SØK_YTELSE, lagSøkYtelseOppgaveData()); // Annen aktør

        entityManager.flush();
        entityManager.clear();

        // Act
        List<BrukerdialogOppgaveEntitet> oppgaver = repository.hentAlleOppgaverForAktør(aktørId);

        // Assert
        assertThat(oppgaver).hasSize(2);
        assertThat(oppgaver).allMatch(o -> o.getAktørId().equals(aktørId));
    }

    @Test
    void skal_hente_oppgaver_basert_på_type_og_status() {
        // Arrange
        BrukerdialogOppgaveEntitet oppgave1 = opprettOppgave(aktørId, OppgaveType.SØK_YTELSE, lagSøkYtelseOppgaveData());
        opprettOppgave(aktørId, OppgaveType.BEKREFT_AVVIK_REGISTERINNTEKT, lagKontrollerInntektOppgaveData());
        BrukerdialogOppgaveEntitet oppgave3 = opprettOppgave(aktørId, OppgaveType.SØK_YTELSE, lagSøkYtelseOppgaveData());

        // Løs én av SØK_YTELSE oppgavene
        oppgave3.løs(null);
        repository.oppdater(oppgave3);

        entityManager.flush();
        entityManager.clear();

        // Act
        List<BrukerdialogOppgaveEntitet> uløstesøkYtelseOppgaver =
            repository.hentOppgaveForType(OppgaveType.SØK_YTELSE, OppgaveStatus.ULØST, aktørId);

        // Assert
        assertThat(uløstesøkYtelseOppgaver).hasSize(1);
        assertThat(uløstesøkYtelseOppgaver.get(0).getOppgavereferanse()).isEqualTo(oppgave1.getOppgavereferanse());
    }

    @ParameterizedTest
    @EnumSource(OppgaveYtelsetype.class)
    void skal_telle_oppgaver_for_type_status_og_ytelse_på_tvers_av_aktører(OppgaveYtelsetype ytelsetype) {
        for (var ytelse : OppgaveYtelsetype.values()) {
            for (var status : OppgaveStatus.values()) {
                var oppgave = opprettOppgave(aktørId, OppgaveType.SØK_YTELSE, lagSøkYtelseOppgaveData(), ytelse);
                oppgave.settStatusVedMigrering(status);
                repository.oppdater(oppgave);
            }
            opprettOppgave(aktørId, OppgaveType.BEKREFT_AVVIK_REGISTERINNTEKT, lagKontrollerInntektOppgaveData(), ytelse);
        }
        opprettOppgave(new AktørId("9876543210987"), OppgaveType.SØK_YTELSE, lagSøkYtelseOppgaveData(), ytelsetype);
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.tellOppgaver(OppgaveType.SØK_YTELSE, OppgaveStatus.ULØST, ytelsetype)).isEqualTo(2);
        for (var status : List.of(OppgaveStatus.LØST, OppgaveStatus.AVBRUTT, OppgaveStatus.UTLØPT)) {
            assertThat(repository.tellOppgaver(OppgaveType.SØK_YTELSE, status, ytelsetype)).isEqualTo(1);
        }
        assertThat(repository.tellOppgaver(OppgaveType.BEKREFT_AVVIK_REGISTERINNTEKT, OppgaveStatus.ULØST, ytelsetype))
            .isEqualTo(1);
    }

    @Test
    void skal_returnere_null_oppgaver_når_ingen_matcher_filtrene() {
        opprettOppgave(aktørId, OppgaveType.SØK_YTELSE, lagSøkYtelseOppgaveData());

        assertThat(repository.tellOppgaver(OppgaveType.SØK_YTELSE, OppgaveStatus.ULØST, OppgaveYtelsetype.AKTIVITETSPENGER))
            .isZero();
        assertThat(repository.tellOppgaver(OppgaveType.SØK_YTELSE, OppgaveStatus.LØST, OppgaveYtelsetype.UNGDOMSYTELSE))
            .isZero();
        assertThat(repository.tellOppgaver(OppgaveType.BEKREFT_AVVIK_REGISTERINNTEKT, OppgaveStatus.ULØST, OppgaveYtelsetype.UNGDOMSYTELSE))
            .isZero();
    }

    @Test
    void skal_returnere_empty_når_oppgave_ikke_finnes() {
        // Act
        Optional<BrukerdialogOppgaveEntitet> oppgave =
            repository.hentOppgaveForOppgavereferanse(UUID.randomUUID(), aktørId);

        // Assert
        assertThat(oppgave).isEmpty();
    }

    @Test
    void skal_ikke_hente_oppgave_for_feil_aktør() {
        // Arrange
        BrukerdialogOppgaveEntitet oppgave = opprettOppgave(aktørId, OppgaveType.SØK_YTELSE, lagSøkYtelseOppgaveData());
        UUID oppgaveReferanse = oppgave.getOppgavereferanse();
        AktørId annenAktørId = new AktørId("9876543210987");

        entityManager.flush();
        entityManager.clear();

        // Act
        Optional<BrukerdialogOppgaveEntitet> hentetOppgave =
            repository.hentOppgaveForOppgavereferanse(oppgaveReferanse, annenAktørId);

        // Assert
        assertThat(hentetOppgave).isEmpty();
    }

    @Test
    void skal_persistere_og_hente_kontroller_registerinntekt_oppgave() {
        // Arrange
        UUID oppgaveReferanse = UUID.randomUUID();

        BrukerdialogOppgaveEntitet oppgave = new BrukerdialogOppgaveEntitet(
            oppgaveReferanse,
            OppgaveType.BEKREFT_AVVIK_REGISTERINNTEKT,
            aktørId,
            OppgaveYtelsetype.UNGDOMSYTELSE,
            null
        );

        LocalDate fraOgMed = LocalDate.of(2026, 2, 1);
        LocalDate tilOgMed = LocalDate.of(2026, 2, 28);
        var oppgaveData = new KontrollerRegisterinntektOppgaveDataEntitet(
            fraOgMed,
            tilOgMed,
            false,
            30000,
            0,
            30000
        );
        oppgaveData.leggTilArbeidOgFrilansInntekt("123456789", "Bedriften AS", 30000);
        oppgaveData.leggTilYtelseInntekt(YtelseType.DAGPENGER, 0);

        oppgave.setOppgaveData(oppgaveData);
        repository.lagre(oppgave);
        entityManager.flush();
        entityManager.clear();

        // Assert
        Optional<BrukerdialogOppgaveEntitet> hentetOppgave = repository.hentOppgaveForOppgavereferanse(oppgaveReferanse, aktørId);

        assertThat(hentetOppgave).isPresent();
        assertThat(hentetOppgave.get().getOppgaveType()).isEqualTo(OppgaveType.BEKREFT_AVVIK_REGISTERINNTEKT);

        var hentetData = (KontrollerRegisterinntektOppgaveDataEntitet) hentetOppgave.get().getOppgaveData();
        assertThat(hentetData.getFraOgMed()).isEqualTo(fraOgMed);
        assertThat(hentetData.getTilOgMed()).isEqualTo(tilOgMed);
        assertThat(hentetData.isGjelderDelerAvMåned()).isFalse();
        assertThat(hentetData.getTotalInntektArbeidFrilans()).isEqualTo(30000);
        assertThat(hentetData.getTotalInntektYtelse()).isZero();
        assertThat(hentetData.getTotalInntekt()).isEqualTo(30000);
        assertThat(hentetData.getArbeidOgFrilansInntekter()).hasSize(1);
        assertThat(hentetData.getArbeidOgFrilansInntekter().get(0).getArbeidsgiverIdentifikator()).isEqualTo("123456789");
        assertThat(hentetData.getArbeidOgFrilansInntekter().get(0).getArbeidsgivernavn()).isEqualTo("Bedriften AS");
        assertThat(hentetData.getArbeidOgFrilansInntekter().get(0).getInntekt()).isEqualTo(30000);
        assertThat(hentetData.getYtelseInntekter()).hasSize(1);
        assertThat(hentetData.getYtelseInntekter().get(0).getYtelsetype()).isEqualTo(YtelseType.DAGPENGER);
    }

    @Test
    void skal_persistere_og_hente_bekreft_opphor_ved_maksdato_oppgave() {
        // Arrange
        UUID oppgaveReferanse = UUID.randomUUID();
        LocalDate sluttdato = LocalDate.of(2026, 3, 31);
        LocalDate maxDato = LocalDate.of(2026, 6, 30);

        BrukerdialogOppgaveEntitet oppgave = new BrukerdialogOppgaveEntitet(
            oppgaveReferanse,
            OppgaveType.BEKREFT_OPPHOR_VED_MAKSDATO,
            aktørId,
            OppgaveYtelsetype.UNGDOMSYTELSE,
            null
        );

        var oppgaveData = new BekreftOpphorVedMaksdatoOppgaveDataEntitet(sluttdato, maxDato);
        oppgave.setOppgaveData(oppgaveData);
        repository.lagre(oppgave);
        entityManager.flush();
        entityManager.clear();

        // Assert
        Optional<BrukerdialogOppgaveEntitet> hentetOppgave =
            repository.hentOppgaveForOppgavereferanse(oppgaveReferanse, aktørId);

        assertThat(hentetOppgave).isPresent();
        assertThat(hentetOppgave.get().getOppgavereferanse()).isEqualTo(oppgaveReferanse);
        assertThat(hentetOppgave.get().getOppgaveType()).isEqualTo(OppgaveType.BEKREFT_OPPHOR_VED_MAKSDATO);
        assertThat(hentetOppgave.get().getAktørId()).isEqualTo(aktørId);
        assertThat(hentetOppgave.get().getStatus()).isEqualTo(OppgaveStatus.ULØST);
        assertThat(hentetOppgave.get().getOppgaveData())
            .isInstanceOf(BekreftOpphorVedMaksdatoOppgaveDataEntitet.class);

        var hentetData = (BekreftOpphorVedMaksdatoOppgaveDataEntitet) hentetOppgave.get().getOppgaveData();
        assertThat(hentetData.getSluttdato()).isEqualTo(sluttdato);
        assertThat(hentetData.getMaxDato()).isEqualTo(maxDato);
    }

    private static KontrollerRegisterinntektOppgaveDataEntitet lagKontrollerInntektOppgaveData() {
        LocalDate fraOgMed = LocalDate.of(2026, 2, 1);
        LocalDate tilOgMed = LocalDate.of(2026, 2, 28);
        var oppgaveData = new KontrollerRegisterinntektOppgaveDataEntitet(
            fraOgMed,
            tilOgMed,
            false,
            30000,
            0,
            30000
        );
        oppgaveData.leggTilArbeidOgFrilansInntekt("123456789", "Bedriften AS", 30000);
        oppgaveData.leggTilYtelseInntekt(YtelseType.DAGPENGER, 0);
        return oppgaveData;
    }

    private static OppgaveDataEntitet lagSøkYtelseOppgaveData() {
        return new SøkYtelseOppgaveDataEntitet(LocalDate.now());
    }

    @Test
    void skal_filtrere_oppgaver_på_ytelsetype() {
        // Arrange
        opprettOppgave(aktørId, OppgaveType.SØK_YTELSE, lagSøkYtelseOppgaveData(), OppgaveYtelsetype.UNGDOMSYTELSE);
        opprettOppgave(aktørId, OppgaveType.BEKREFT_AVVIK_REGISTERINNTEKT, lagKontrollerInntektOppgaveData(), OppgaveYtelsetype.AKTIVITETSPENGER);
        opprettOppgave(aktørId, OppgaveType.BEKREFT_AVVIK_REGISTERINNTEKT, lagKontrollerInntektOppgaveData(), OppgaveYtelsetype.UNGDOMSYTELSE);

        entityManager.flush();
        entityManager.clear();

        // Act
        List<BrukerdialogOppgaveEntitet> ungdomsytelseOppgaver = repository.hentAlleOppgaverForAktør(aktørId, OppgaveYtelsetype.UNGDOMSYTELSE);
        List<BrukerdialogOppgaveEntitet> aktivitetspengerOppgaver = repository.hentAlleOppgaverForAktør(aktørId, OppgaveYtelsetype.AKTIVITETSPENGER);

        // Assert
        assertThat(ungdomsytelseOppgaver).hasSize(2);
        assertThat(ungdomsytelseOppgaver).allMatch(o -> o.getYtelsetype() == OppgaveYtelsetype.UNGDOMSYTELSE);
        assertThat(aktivitetspengerOppgaver).hasSize(1);
        assertThat(aktivitetspengerOppgaver).allMatch(o -> o.getYtelsetype() == OppgaveYtelsetype.AKTIVITETSPENGER);
    }

    @Test
    void skal_hente_alle_oppgaver_uavhengig_av_ytelsetype_når_ytelsetype_er_null() {
        // Arrange
        opprettOppgave(aktørId, OppgaveType.SØK_YTELSE, lagSøkYtelseOppgaveData(), OppgaveYtelsetype.UNGDOMSYTELSE);
        opprettOppgave(aktørId, OppgaveType.BEKREFT_AVVIK_REGISTERINNTEKT, lagKontrollerInntektOppgaveData(), OppgaveYtelsetype.AKTIVITETSPENGER);

        entityManager.flush();
        entityManager.clear();

        // Act
        List<BrukerdialogOppgaveEntitet> alleOppgaver = repository.hentAlleOppgaverForAktør(aktørId);

        // Assert
        assertThat(alleOppgaver).hasSize(2);
        assertThat(alleOppgaver).anyMatch(o -> o.getYtelsetype() == OppgaveYtelsetype.UNGDOMSYTELSE);
        assertThat(alleOppgaver).anyMatch(o -> o.getYtelsetype() == OppgaveYtelsetype.AKTIVITETSPENGER);
    }

    // Hjelpemetode for å opprette testoppgaver
    private BrukerdialogOppgaveEntitet opprettOppgave(AktørId aktørId, OppgaveType type, OppgaveDataEntitet oppgaveData) {
        return opprettOppgave(aktørId, type, oppgaveData, OppgaveYtelsetype.UNGDOMSYTELSE);
    }

    private BrukerdialogOppgaveEntitet opprettOppgave(AktørId aktørId, OppgaveType type, OppgaveDataEntitet oppgaveData, OppgaveYtelsetype ytelsetype) {
        UUID oppgaveReferanse = UUID.randomUUID();

        BrukerdialogOppgaveEntitet oppgave = new BrukerdialogOppgaveEntitet(
            oppgaveReferanse,
            type,
            aktørId,
            ytelsetype,
            null
        );

        oppgave.setOppgaveData(oppgaveData);
        repository.lagre(oppgave);
        return oppgave;
    }

}
