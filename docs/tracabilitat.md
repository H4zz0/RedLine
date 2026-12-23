# Traçabilitat de les amenaces prioritàries

Versió 2 · 23 de desembre de 2026.
Les amenaces surten de l'anàlisi STRIDE de l'AA1.1 (apartat 5). Són les tres amb més prioritat: E04, E06 i E08.
L'evidència són els commits i les PR del repositori, els tests automàtics i les proves manuals de `docs/proves-api.http`.

## Resum

| Amenaça | Requisit AA1.1 | Flux DFD | STRIDE | Requisit de seguretat | Control | Prova | Evidència |
|---|---|---|---|---|---|---|---|
| E04 · baixar-se l'informe d'una altra organització | R04, R01 (CU-03) | P4.2 baixada, F2.10, F2.11, F2.12 | Information Disclosure | A cada baixada, el servidor comprova que el fitxer és d'un encàrrec que l'usuari pot veure | `FileService.download` crida `EngagementAccess.loadIfAllowed` amb l'encàrrec del fitxer. Si no hi té accés, 403 i `ACCESS_DENIED` al registre | `FileServiceTest` i prova 41 de `proves-api.http` | [PR #26](https://github.com/H4zz0/RedLine/pull/26), [b766397](https://github.com/H4zz0/RedLine/commit/b766397), [7631f17](https://github.com/H4zz0/RedLine/commit/7631f17) |
| E06 · un auditor es posa en encàrrecs que no li toquen | R01, R02 (CU-01) | P2.2 assignació, F2.3 | Elevation of Privilege | El servidor mira el perfil a cada crida. Només l'administrador assigna auditors | `assignAuditors` respon 403 si no és ADMIN. El control d'accés és un de sol (`EngagementAccess`). El 403 queda al registre amb l'id de l'encàrrec | `EngagementTransitionsTest` i proves 23, 25 i 48 de `proves-api.http` | [PR #19](https://github.com/H4zz0/RedLine/pull/19), [PR #27](https://github.com/H4zz0/RedLine/pull/27), [383ce2b](https://github.com/H4zz0/RedLine/commit/383ce2b), [796b94a](https://github.com/H4zz0/RedLine/commit/796b94a) |
| E08 · un comentari que s'executa al navegador | R03 (CU-02) | P3 comentaris, F1.6, F1.7 | Information Disclosure | No acceptar HTML als comentaris i mostrar sempre el text com a text | El servidor rebutja `<` i `>` amb un 400. React pinta el text amb `{}` i no hi ha cap `dangerouslySetInnerHTML` | T4: `CommentRequestE08Test` i prova al navegador del 18/12 | [PR #20](https://github.com/H4zz0/RedLine/pull/20), [e7406e6](https://github.com/H4zz0/RedLine/commit/e7406e6), [e2e7a73](https://github.com/H4zz0/RedLine/commit/e2e7a73) |

## E04 · baixar-se l'informe d'una altra organització

A l'AA1.1 és la prioritat 1. N'hi ha prou amb ser client i canviar un número a la petició.

Control:
- `GET /api/files/{id}` busca el fitxer i després crida `EngagementAccess.loadIfAllowed` amb l'encàrrec del fitxer. Mai es fia de l'id de l'URL.
- Si l'usuari no pot veure l'encàrrec, respon 403 i queda `ACCESS_DENIED` al registre, amb l'id de l'encàrrec (E7).
- Si el fitxer no existeix, respon 404.
- La baixada surt sempre com a adjunt (`Content-Disposition: attachment`) i amb `X-Content-Type-Options: nosniff`. El navegador no l'obre ni endevina el tipus.
- Els fitxers es guarden fora del repositori i de la base de dades, amb un nom intern UUID. La llista de fitxers no dona mai la ruta ni el nom intern.
- Cada baixada correcta també queda al registre (`FILE_DOWNLOAD`).

Proves:
- `FileServiceTest`: `unClientDUnaAltraEmpresaNoPotBaixarElFitxer` i `elClientDeLEncarrecBaixaElFitxerIQuedaAlRegistre`.
- `proves-api.http`, prova 38: el client baixa el seu fitxer. Espera 200, adjunt i `nosniff`.
- `proves-api.http`, prova 41: `client2` intenta baixar el fitxer d'Empresa A. Espera 403 i `ACCESS_DENIED` al registre.

Pendent:
- Prova manual des del navegador a la prova conjunta del 23/12.
- El fitxer encara es guarda sense xifrar. El xifratge (C01) està en el TDD cicle 2 de l'Oscar.

## E06 · un auditor es posa en encàrrecs que no li toquen

Control:
- `EngagementService.assignAuditors` mira el perfil de la sessió, mai el que envia el navegador. Si no és ADMIN, respon 403.
- Des del 21/12, R02 i R03 fan servir el mateix control d'accés (`EngagementAccess`). Ja no hi ha dues comprovacions diferents.
- El 403 queda al registre amb l'id de l'encàrrec (E7).
- Només es pot assignar un encàrrec en `SOLICITAT`. Si no, 400 i `ENGAGEMENT_ASSIGN` amb resultat `FAIL` al registre.
- La vista només mostra el formulari d'assignar a l'administrador i només en `SOLICITAT`, però la seguretat és al servidor.
- A més, només l'auditor assignat pot afegir vulnerabilitats, i només en `EN_EXECUCIO` (E2).

Proves:
- `EngagementTransitionsTest`: `niLAuditorNiElClientPodenAcordarLAbast` (TDD cicle 1).
- `proves-api.http`, prova 23: el client intenta assignar auditors. Espera 403.
- `proves-api.http`, prova 25: l'auditor intenta assignar-se ell mateix. Espera 403.
- `proves-api.http`, prova 48: l'admin torna a assignar un encàrrec que ja no és `SOLICITAT`. Espera 400.

## E08 · un comentari que s'executa al navegador

Control:
- `CommentRequest` només accepta text sense `<` ni `>` (`@Pattern`). Si no, el servidor respon 400 i no guarda res.
- També es valida que el comentari no sigui buit i que no passi de 2000 caràcters.
- A React tot el text es pinta amb `{}`. Així surt sempre com a text, mai com a HTML.
- El nom dels fitxers també el posa l'usuari, i també es mostra sempre com a text.

Proves:
- T4 (`CommentRequestE08Test`): rebutja `<script>alert(1)</script>`, rebutja `<img src=x onerror=alert(1)>`, accepta un text normal i rebutja un comentari buit. Els 4 tests passen.
- Prova conjunta del 18/12: `<img src=x onerror=alert(1)>` es rebutja amb "Dades no vàlides" i no s'executa res.

Límit: el servidor també rebutja un text normal amb `<` o `>`, per exemple "x < y". Ho acceptem perquè és més simple i més segur.