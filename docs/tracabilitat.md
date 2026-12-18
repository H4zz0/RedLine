# Traçabilitat de les amenaces prioritàries

Versió 1 · 18 de desembre de 2026.
Les amenaces surten de l'anàlisi STRIDE de l'AA1.1 (apartat 5). Són les tres amb més prioritat: E04, E06 i E08.
L'evidència són els commits i les PR del repositori. La taula s'anirà completant fins al tancament del 30 de desembre.

## Resum

| Amenaça | Requisit AA1.1 | Flux DFD | STRIDE | Requisit de seguretat | Control | Prova | Evidència |
|---|---|---|---|---|---|---|---|
| E04 · baixar-se l'informe d'una altra organització | R04, R01 (CU-03) | P4.2 baixada, F2.10, F2.11, F2.12 | Information Disclosure | A cada baixada, el servidor comprova que el fitxer és d'un encàrrec de l'organització de qui el demana | Pendent. Falta l'endpoint de baixada amb la comprovació | Pendent | [PR #18](https://github.com/H4zz0/RedLine/pull/18), [d975dbc](https://github.com/H4zz0/RedLine/commit/d975dbc) |
| E06 · un auditor es posa en encàrrecs que no li toquen | R01, R02 (CU-01) | P2.2 assignació, F2.3 | Elevation of Privilege | El servidor mira el perfil a cada crida. Només l'administrador assigna auditors | `assignAuditors` respon 403 si no és ADMIN. L'accés denegat queda al registre | `EngagementTransitionsTest` i proves 23 i 25 de `proves-api.http` | [PR #19](https://github.com/H4zz0/RedLine/pull/19), [383ce2b](https://github.com/H4zz0/RedLine/commit/383ce2b), [3ccbf67](https://github.com/H4zz0/RedLine/commit/3ccbf67) |
| E08 · un comentari que s'executa al navegador | R03 (CU-02) | P3 comentaris, F1.6, F1.7 | Information Disclosure | No acceptar HTML als comentaris i mostrar sempre el text com a text | El servidor rebutja `<` i `>` amb un 400. React pinta el text amb `{}` i no hi ha cap `dangerouslySetInnerHTML` | T4: `CommentRequestE08Test` i prova al navegador | [PR #20](https://github.com/H4zz0/RedLine/pull/20), [e7406e6](https://github.com/H4zz0/RedLine/commit/e7406e6), [e2e7a73](https://github.com/H4zz0/RedLine/commit/e2e7a73) |

## E04 · baixar-se l'informe d'una altra organització

A l'AA1.1 és la prioritat 1. N'hi ha prou amb ser client i canviar un número a la petició.

Què hi ha ara:
- Els fitxers es guarden fora del repositori i fora de la base de dades (`FileStorageService`, PR #18).
- Cada organització té una quota d'espai.
- El registre d'auditoria ja apunta els accessos denegats (commit d975dbc).
- Per a les vulnerabilitats i els comentaris ja comprovem que l'encàrrec és de l'organització de l'usuari (`EngagementAccess`). Un client d'una altra empresa rep un 403.

Què falta:
- L'endpoint de baixada, amb la mateixa comprovació per a cada fitxer. Està previst del 19 al 23 de desembre.
- La prova: entrar com a client de l'Empresa B, demanar un fitxer de l'Empresa A i veure que dona 403 i que queda al registre.

## E06 · un auditor es posa en encàrrecs que no li toquen

Control:
- `EngagementService.assignAuditors` mira el perfil de la sessió, mai el que envia el navegador. Si no és ADMIN, respon 403.
- El 403 queda al registre d'auditoria.
- La vista només mostra el formulari d'assignar a l'administrador, però la seguretat és al servidor.
- A més, només l'auditor assignat pot afegir vulnerabilitats a un encàrrec (`VulnerabilityService`).

Proves:
- `EngagementTransitionsTest`: `niLAuditorNiElClientPodenAcordarLAbast` (TDD cicle 1).
- `proves-api.http`, prova 23: el client intenta assignar auditors. Espera 403.
- `proves-api.http`, prova 25: l'auditor intenta assignar-se ell mateix. Espera 403.

## E08 · un comentari que s'executa al navegador

Control:
- `CommentRequest` només accepta text sense `<` ni `>` (`@Pattern`). Si no, el servidor respon 400 i no guarda res.
- També es valida que el comentari no sigui buit i que no passi de 2000 caràcters.
- A React tot el text es pinta amb `{}`. Així surt sempre com a text, mai com a HTML.

Proves:
- T4 (`CommentRequestE08Test`): rebutja `<script>alert(1)</script>`, rebutja `<img src=x onerror=alert(1)>`, accepta un text normal i rebutja un comentari buit. Els 4 tests passen.
- Prova al navegador: com a client, escriure `<script>alert(1)</script>`. Surt "Dades no vàlides", no s'executa res i el comentari no es guarda.

Límit: el servidor també rebutja un text normal amb `<` o `>`, per exemple "x < y". Ho acceptem perquè és més simple i més segur.