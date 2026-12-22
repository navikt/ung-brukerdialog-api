package no.nav.ung.brukerdialog.oppgave;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import no.nav.k9.felles.jpa.HibernateVerktøy;
import no.nav.ung.brukerdialog.kontrakt.oppgaver.OppgaveStatus;
import no.nav.ung.brukerdialog.kontrakt.oppgaver.OppgaveType;
import no.nav.ung.brukerdialog.kontrakt.oppgaver.OppgaveYtelsetype;
import no.nav.ung.brukerdialog.typer.AktørId;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class BrukerdialogOppgaveRepository {

    private EntityManager entityManager;

    public BrukerdialogOppgaveRepository() {
        // CDI proxy
    }

    @Inject
    public BrukerdialogOppgaveRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public long tellOppgaver(OppgaveType type, OppgaveStatus status, OppgaveYtelsetype ytelsetype) {
        return entityManager.createQuery(
                "SELECT COUNT(o) FROM BrukerdialogOppgave o " +
                    "WHERE o.oppgaveType = :type AND o.status = :status AND o.ytelsetype = :ytelsetype",
                Long.class)
            .setParameter("type", type)
            .setParameter("status", status)
            .setParameter("ytelsetype", ytelsetype)
            .getSingleResult();
    }

    public List<BrukerdialogOppgaveEntitet> hentAlleOppgaverForAktør(AktørId aktørId) {
        return hentAlleOppgaverForAktør(aktørId, null);
    }

    public List<BrukerdialogOppgaveEntitet> hentAlleOppgaverForAktør(AktørId aktørId, OppgaveYtelsetype ytelsetype) {
        if (ytelsetype != null) {
            TypedQuery<BrukerdialogOppgaveEntitet> query = entityManager.createQuery(
                "SELECT o FROM BrukerdialogOppgave o WHERE o.aktørId = :aktørId AND o.ytelsetype = :ytelsetype ORDER BY o.opprettetTidspunkt DESC",
                BrukerdialogOppgaveEntitet.class
            );
            query.setParameter("aktørId", aktørId);
            query.setParameter("ytelsetype", ytelsetype);
            return query.getResultList();
        }
        TypedQuery<BrukerdialogOppgaveEntitet> query = entityManager.createQuery(
            "SELECT o FROM BrukerdialogOppgave o WHERE o.aktørId = :aktørId ORDER BY o.opprettetTidspunkt DESC",
            BrukerdialogOppgaveEntitet.class
        );
        query.setParameter("aktørId", aktørId);
        return query.getResultList();
    }

    public Optional<BrukerdialogOppgaveEntitet> hentOppgaveForOppgavereferanse(UUID oppgavereferanse, AktørId aktørId) {
        TypedQuery<BrukerdialogOppgaveEntitet> query = entityManager.createQuery(
            "SELECT o FROM BrukerdialogOppgave o WHERE o.oppgavereferanse = :oppgavereferanse AND o.aktørId = :aktørId",
            BrukerdialogOppgaveEntitet.class
        );
        query.setParameter("oppgavereferanse", oppgavereferanse);
        query.setParameter("aktørId", aktørId);
        return HibernateVerktøy.hentUniktResultat(query);
    }

    public List<BrukerdialogOppgaveEntitet> hentOppgaveForType(OppgaveType type, OppgaveStatus status, AktørId aktørId) {
        TypedQuery<BrukerdialogOppgaveEntitet> query = entityManager.createQuery(
            "SELECT o FROM BrukerdialogOppgave o WHERE o.oppgaveType = :type AND o.status = :status AND o.aktørId = :aktørId",
            BrukerdialogOppgaveEntitet.class
        );
        query.setParameter("type", type);
        query.setParameter("status", status);
        query.setParameter("aktørId", aktørId);
        return query.getResultList();
    }

    public Optional<BrukerdialogOppgaveEntitet> hentOppgaveForOppgavereferanse(UUID oppgavereferanse) {
        TypedQuery<BrukerdialogOppgaveEntitet> query = entityManager.createQuery(
            "SELECT o FROM BrukerdialogOppgave o WHERE o.oppgavereferanse = :oppgavereferanse",
            BrukerdialogOppgaveEntitet.class
        );
        query.setParameter("oppgavereferanse", oppgavereferanse);
        return HibernateVerktøy.hentUniktResultat(query);
    }

    public BrukerdialogOppgaveEntitet endreFrist(UUID oppgaveReferanse, AktørId aktørId, LocalDateTime nyFrist) {
        var brukerdialogOppgaveEntitet = hentOppgaveForOppgavereferanse(oppgaveReferanse, aktørId).orElseThrow(() ->
            new IllegalArgumentException("Fant ingen oppgave for oppgaveReferanse " + oppgaveReferanse)
        );
        brukerdialogOppgaveEntitet.setFristTid(nyFrist);
        return oppdater(brukerdialogOppgaveEntitet);
    }

    public void lagre(BrukerdialogOppgaveEntitet oppgave) {
        entityManager.persist(oppgave);
        entityManager.persist(oppgave.getOppgaveData());
        entityManager.flush();
    }

    public BrukerdialogOppgaveEntitet oppdater(BrukerdialogOppgaveEntitet oppgave) {
        BrukerdialogOppgaveEntitet merged = entityManager.merge(oppgave);
        lagre(merged);
        return merged;
    }
}
