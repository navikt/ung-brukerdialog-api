---
description: "Testkvalitet: verifiser oppførsel i produksjonskoden, ikke mock-oppsettet."
applyTo: "**/*.java"
---

# Tester som avdekker feil

- Test observerbar oppførsel i produksjonskoden. Det skal være tydelig hvilken
  konkret feil hver test kan avdekke.
- Ikke skriv tester som bare konfigurerer en mock til å returnere en verdi og
  sjekker at en metode uten egen logikk returnerer samme verdi.
- Unngå tester som bare verifiserer triviell delegering. Kontroller metodekall når
  selve interaksjonen er et krav, for eksempel at avvist tilgang hindrer skriving.
- Bruk mocks til å avgrense avhengigheter når testen fortsatt verifiserer
  meningsfull logikk, som beregninger, validering eller feilhåndtering.
- Test databasefiltrering og telling mot testdatabasen med varierte testdata.
  Et mocket repository-resultat verifiserer ikke spørringen.
- Ikke legg til tester bare for å øke testdekningen eller antallet tester.
  En kort test er nyttig hvis den avdekker en reell feil. Lengden er ikke kriteriet.

Eksempel: For et telle-endepunkt skal testene verifisere at feil type, status eller
ytelse utelukker oppgaver fra tellingen, og at ingen treff gir 0. En test som
mocker antallet til 42 og bare sjekker at endepunktet returnerer 42, gir ikke
tilsvarende verdi.
