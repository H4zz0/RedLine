# Estat del projecte i fites · RedLine (AA1.2)

Equip: Hamza El Haddad, Oscar Saborido i Nicolau Mesalles.
Última actualització: 18 de desembre de 2026.

Aquest document resumeix què tenim fet a cada fita del calendari, on es pot comprovar (PR i commits de `develop`) i què queda pendent. Les dates són les dels commits i dels merges a GitHub.

## 1. Repartiment de la feina

Hem separat el projecte per capes del patró MVC, de manera que cada persona té una part identificable:

| Persona | Capa | Requisits | Branca |
|---|---|---|---|
| Hamza | Controlador i seguretat | R01, R02, R06, Spring Security, TDD cicle 1 | `feature/api-seguretat` |
| Oscar | Model i bases de dades | R04, R07, registre intern, control criptogràfic (C01) | `feature/model-bases-de-dades` |
| Nico | Vista (React) | R03, R05, amenaça E08, documentació | `feature/vista-react` |

Cada requisit té la seva issue (#1 a #8) amb el criteri d'acceptació. Tota la feina entra a `develop` amb una PR.

## 2. Fites

### Fita de l'11 de desembre

> Repartir tasques, configurar les dues bases i mostrar una pantalla de React que llegeix una dada de la base a través de l'API.

**Estat: feta, amb retard.** El repositori es va crear el 14 de desembre i la fita es va completar el 16.

| Què | Evidència |
|---|---|
| Repartiment, issues i branques | Issues #1 a #8, PR #9 (14/12) |
| Dues bases separades amb usuaris SQL propis | PR #10 (15/12): `backend/db/01_rols.sql`, `02_app_db.sql`, `03_audit_db.sql` |
| Format del registre intern | `audit_log`: data i hora, acció, resultat, `request_id`, actor, encàrrec, recurs i detall curt |
| React llegeix una dada de la base | PR #14 i PR #15 (16/12): `GET /api/engagements` i la vista amb l'API real |

### Fita del 18 de desembre

> Recorreguts principals integrats amb els tres perfils, permisos al servidor i primer cicle TDD.

**Estat: feta.**

| Què | Evidència |
|---|---|
| Login i logout amb usuari i contrasenya propis (BCrypt, CSRF, sessió) | PR #12 (15/12), commit f09ee14 |
| Cada perfil veu només els seus encàrrecs | PR #14 (16/12) |
| Client: demana una auditoria | PR #19 (backend, 17/12), PR #24 (formulari, 18/12) |
| Admin: assigna auditors (només ell, amenaça E06) | PR #19 (backend), PR #24 (pantalla) |
| Auditor: canvia l'estat i apunta vulnerabilitats | PR #19 (estats), PR #20 (vulnerabilitats, 17/12) |
| Comentaris sense HTML (amenaça E08) | PR #20: `CommentRequestE08Test` |
| Permisos comprovats al servidor | `EngagementService`, `EngagementAccess`, `SecurityConfig` |
| Registre intern: login fallit i canvi d'estat | PR #17 (16/12), PR #21 (18/12) |
| El registre no guarda secrets | PR #23 (18/12): `AuditNoSecretsTest` |
| TDD cicle 1 (regles de canvi d'estat) | Vermell bc03bd7, verd 383ce2b, refactor 509b61b, dins la PR #19 |

## 3. Recorregut que es pot provar ara

Comptes de mostra (els crea `DevDataSeeder` en el perfil `dev`; la contrasenya surt de la variable d'entorn `REDLINE_SEED_PASSWORD`, no és al repositori):

| Compte | Perfil | Organització |
|---|---|---|
| `client@redline.test` | CLIENT | Empresa A |
| `client2@redline.test` | CLIENT | Empresa B |
| `auditor@redline.test` | AUDITOR | Consultora |
| `admin@redline.test` | ADMIN | Consultora |

Recorregut:
1. El client entra i demana una auditoria. L'encàrrec queda en estat `SOLICITAT`.
2. L'administrador hi assigna un auditor. Passa a `ABAST_ACORDAT`.
3. L'auditor el posa en execució (`EN_EXECUCIO`) i hi afegeix una vulnerabilitat.
4. El client hi deixa un comentari.
5. Tot queda apuntat a `audit_db`.

Les proves de cada pas contra l'API, amb el resultat esperat (vàlids i rebutjats), són a `docs/proves-api.http` (proves 1 a 34).

## 4. Regles de canvi d'estat

| De → A | Qui ho pot fer |
|---|---|
| `SOLICITAT` → `ABAST_ACORDAT` | Només l'administrador, en assignar auditors |
| `ABAST_ACORDAT` → `EN_EXECUCIO` | L'auditor assignat |
| `EN_EXECUCIO` → `INFORME_LLIURAT` | L'auditor assignat |
| `INFORME_LLIURAT` → `TANCAT` | El client de l'encàrrec o l'administrador |
| Qualsevol altre canvi | 400, i la base no canvia |

## 5. Proves automàtiques actuals

| Classe | Què comprova |
|---|---|
| `EngagementTransitionsTest` | Regles de canvi d'estat (12 tests, TDD cicle 1) |
| `EngagementServiceAuditTest` | Que la creació, l'assignació i els canvis d'estat queden al registre |
| `AuditServiceTest` | Que el registre desa tots els camps i talla el detall |
| `AuditNoSecretsTest` | Que el login fallit només guarda la IP, el correcte no guarda detall i un 403 no guarda els paràmetres de l'URL |
| `FileStorageServiceTest` | Format (també un executable canviat de nom), fitxer buit, quota, nom intern UUID i que la ruta no surti mai del directori |
| `CommentRequestE08Test` | Que els comentaris amb HTML es rebutgen |

## 6. Desviacions

- **Retard d'inici:** vam començar el repositori el 14 de desembre, i la fita de l'11 es va tancar el 16.
- **Un commit directe a `develop`** (f09ee14, 15/12) sense PR. Va ser una correcció urgent del login, perquè els usuaris de prova en memòria no deixaven arrencar el backend a la resta de l'equip. Des d'aleshores tot entra amb PR.
- **Dues identitats de git d'en Hamza** (`H4zz0` i `HamzaEnti`) per un correu mal configurat a l'ordinador. Corregit el 17/12. Els commits són de la mateixa persona.
- **Control d'accés duplicat:** R02 té la seva pròpia comprovació d'accés i R03 fa servir `EngagementAccess`. Funcionen igual; els unificarem la setmana del 21.

## 7. Prova conjunta del 18 de desembre

Feta el 18/12 cap a les 20:45, amb `develop` al commit a16a1e4 (merge de la PR #24), backend, frontend i les dues bases en local.

**Tests automàtics:** 44 de 44 en verd (captura `Fita18_tests_develop_44de44.jpg`).

**Recorregut des del navegador:**

| Pas | Part de | Resultat |
|---|---|---|
| Login i logout amb els 4 comptes | Hamza | Funciona, amb l'error E1 de sota |
| Cada perfil veu només els seus encàrrecs (`client2` només veu l'encàrrec 2 d'Empresa B) | Hamza | Correcte |
| El client demana una auditoria amb el formulari | Nico + Hamza | Correcte: encàrrec 7 en `SOLICITAT` |
| L'admin assigna l'auditor a l'encàrrec 2 des de la pantalla | Nico + Hamza | Correcte: passa a `ABAST_ACORDAT` |
| L'auditor afegeix una vulnerabilitat a l'encàrrec 6 | Nico | Correcte, i el client la veu |
| L'auditor i el client comenten | Nico | Correcte |
| Comentari `<img src=x onerror=alert(1)>` (E08) | Nico | Rebutjat amb "Dades no vàlides" i no s'executa res |
| L'auditor intenta veure, comentar o assignar-se a l'encàrrec 2 d'una altra empresa | Nico + Hamza | 403 a tot |
| `client2` intenta llegir vulnerabilitats, comentaris o tancar l'encàrrec 1 | Nico + Hamza | 403 a tot |
| Saltar-se estats (`ABAST_ACORDAT` → `TANCAT`) | Hamza | 400 i no canvia res |
| Id no numèric a l'URL | Hamza | 400 |
| Tot queda a `audit_db`: logins, logouts, 403, assignació i canvis d'estat rebutjats | Oscar | Correcte, sense correus ni contrasenyes |

## 8. Errors a solucionar els propers dies

Trobats a la prova conjunta. Cap bloqueja la fita del 18, però s'han d'arreglar abans del 30.

| Id | Error | Com reproduir-lo | Causa | Qui |
|---|---|---|---|---|
| E1 | El primer login després de sortir dona "No tens permís"; si tornes a clicar, entra | Sortir i tornar a entrar amb qualsevol compte | El logout esborra la cookie del token CSRF i el formulari envia el login sense token. La resposta 403 en crea un de nou, per això el segon intent funciona. Cada intent fallit deixa un `ACCESS_DENIED` al registre | Nico (fer un GET abans del login si no hi ha token) |
| E2 | L'auditor pot afegir vulnerabilitats a un encàrrec que no està en execució | Com a auditor, afegir una vulnerabilitat a l'encàrrec 1 (`ABAST_ACORDAT`): respon 201 | `VulnerabilityService` comprova que és l'auditor assignat però no l'estat. Només s'hauria de poder en `EN_EXECUCIO` | Nico |
| E3 | No hi ha cap botó per canviar d'estat a la web | L'auditor no pot passar un encàrrec a `EN_EXECUCIO` ni a `INFORME_LLIURAT`, ni el client tancar-lo | L'API (`PUT /status`) existeix, però la vista no la fa servir | Nico |
| E4 | El formulari d'assignar auditors surt també quan l'encàrrec ja està assignat, i llavors falla | Com a admin, assignar un auditor a l'encàrrec 1 | Només es pot assignar en `SOLICITAT`. A més, el rebuig queda al registre com a `ENGAGEMENT_STATUS` en lloc d'`ENGAGEMENT_ASSIGN` | Nico (amagar-lo) i Hamza (nom de l'acció) |
| E5 | L'admin ha d'escriure a mà l'id de l'auditor | Pantalla d'assignar auditors | No hi ha cap endpoint que llisti els auditors | Hamza (endpoint) i Nico (desplegable) |
| E6 | Crear vulnerabilitats i comentaris no queda al registre | Afegir una vulnerabilitat i mirar `audit_log` | `VulnerabilityService` i `CommentService` no criden `AuditService` | Oscar |
| E7 | Els 403 queden al registre sense l'id de l'encàrrec | Mirar `audit_log`: `engagement_id` és nul i l'encàrrec només surt dins del text | El gestor dels 403 no extreu l'id de la ruta | Hamza |
| E8 | No es pot marcar una vulnerabilitat com a arreglada | — | Falta l'endpoint i la pantalla (estat `ARREGLADA`) | Nico |
| E9 | Encara no es poden pujar ni baixar fitxers | — | `FileStorageService` existeix, però no té endpoint ni pantalla. Sense això, l'amenaça E04 no té prova | Oscar (endpoints) i Nico (pantalla) |

Evidències: `Fita18_client_crea_encarrec.jpg`, `Fita18_E08_comentari_html_rebutjat.jpg` i `Fita18_registre_audit_prova_conjunta.jpg`.

## 9. Problemes trobats i com els hem resolt

### Git i GitHub

| Problema | Què vam fer |
|---|---|
| Sense voler vam enviar canvis a `main` | Ho vam desfer i vam tornar a deixar `main` com estava. Des d'aleshores, totes les PR van cap a `develop` i comprovem la base abans de crear-les |
| Sense voler vam esborrar una branca | La vam recuperar. Ara, en fer merge d'una PR, no cliquem "Delete branch" |
| Conflicte a `application.properties` entre la PR #12 (seguretat) i la #10 (bases de dades), perquè tots dos tocaven el mateix fitxer | El vam resoldre a mà deixant les dues configuracions |
| Els commits d'en Hamza sortien amb dos noms (`H4zz0` i `HamzaEnti`) perquè el correu de git tenia el domini mal escrit | Vam corregir el correu de git del repositori el 17/12 |
| La regla `storage/` del `.gitignore` també ignorava la carpeta de codi `model/storage` | La vam canviar per `/storage/` i `/backend/storage/` (a2af653). Ho va detectar l'assistent d'IA de l'Oscar |

### Entorn i execució

| Problema | Què vam fer |
|---|---|
| El backend no arrencava: els usuaris de prova en memòria demanaven una variable (`DEV_PASSWORD`) diferent de la de les dades de mostra (`REDLINE_SEED_PASSWORD`) | Vam substituir els usuaris en memòria pels de la base (f09ee14) |
| No recordàvem la contrasenya de l'usuari `postgres` del PostgreSQL instal·lat | Vam aixecar PostgreSQL 17 en Docker i vam aturar el servei local, que ocupava el port 5432 |
| El projecte necessita Java 25 i només hi havia el JDK 21 | Vam instal·lar Temurin 25 amb `JAVA_HOME` |

### Codi i proves

| Problema | Què vam fer |
|---|---|
| Després d'un logout, el següent login donava 403 perquè el logout esborra el token CSRF | És el comportament correcte. El frontend fa un GET abans del login i ho hem documentat a `proves-api.http` |
| Un id que no era un número a l'URL (`/api/engagements/abc`) donava 500 | Ara respon 400 (2990123) |
| Control d'accés duplicat entre R02 i R03 | Pendent d'unificar la setmana del 21 |

### Treball amb la IA

| Problema | Què vam fer |
|---|---|
| L'assistent d'IA va copiar fitxers a la carpeta del repositori sense que l'hi haguéssim demanat | Els vam treure i vam fixar una norma: la IA no fa commits ni push, i no deixa fitxers al repo si no l'hi demanem |
| L'assistent d'IA va incloure dins de R02 (Hamza) el registre dels canvis d'estat, que era la casella 8 de l'Oscar | Ho vam treure abans del commit i hi vam deixar comentaris perquè ho fes l'Oscar (PR #21) |

### Problemes de l'Oscar

(Pendent que l'Oscar els afegeixi.)

### Problemes del Nico

(Pendent que el Nico els afegeixi.)

## 10. Pendent i riscos

| Què | Risc | Quan |
|---|---|---|
| Endpoints de pujada i baixada de fitxers (R04) | Sense ells, l'amenaça E04 no té control ni prova | 19–23 des. |
| Control criptogràfic (C01) i TDD cicle 2 | Requisit indispensable | 19–30 des. |
| Proves HTTP automàtiques amb casos vàlids i rebutjats | Ara les proves HTTP són manuals | 24–30 des. |
| README amb les ordres per Linux i prova en una altra màquina | Requisit indispensable | 28–30 des. |
| `docs/decisions.md` i document de metodologia amb IA | Requisit indispensable (IA) | 19–30 des. |
| Branca `release`, build i etiqueta `v1.0.0-aa1.2` | Tancament tècnic | 30 des. |

Límit acceptat: els comentaris rebutgen qualsevol `<` o `>`, també en un text normal com "x < y". És més simple i més segur.
