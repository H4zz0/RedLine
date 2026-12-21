# Decisions tècniques · RedLine (AA1.2)

Per a cada decisió expliquem el context, les alternatives que vam valorar, per què vam triar la que hi ha, com ho vam comprovar i quin límit té. Les decisions estan agrupades per qui se'n va encarregar, perquè es vegi l'aportació de cadascú. La part del Nico de N1 a N3 la va escriure ell. Al final hi ha les que vam prendre en equip.

Aquest fitxer l'hem redactat amb ajuda d'IA, amb el permís del professor per a aquesta edició. Ho expliquem al document de metodologia d'IA.

---

## Hamza · controlador i seguretat

### H1. Sessió de servidor amb cookie HttpOnly, en lloc de JWT

**Context.** R01 demana iniciar i tancar sessió en local amb usuari i contrasenya propis. Necessitàvem decidir com el navegador demostra a l'API qui és a cada petició.

**Alternatives.**
- JWT guardat a `localStorage` i enviat a la capçalera `Authorization`.
- JWT dins d'una cookie.
- Sessió de servidor de Spring Security amb la cookie `JSESSIONID`.

**Criteri.** Un JWT a `localStorage` el pot llegir qualsevol script de la pàgina, i amb un XSS es podria robar la sessió. La cookie HttpOnly no es pot llegir des de JavaScript. A més, la sessió de servidor s'invalida de debò al logout, mentre que un JWT és vàlid fins que caduca. Spring Security ja porta la sessió feta, i no havíem d'implementar ni signar tokens nosaltres. Hi vam afegir `SameSite=Lax` i una caducitat de 30 minuts.

**Verificació.** Amb `docs/proves-api.http`: el login retorna l'usuari i la cookie, `/api/auth/me` funciona amb sessió, i després del logout `/me` torna 401. Ho vam repetir a la prova conjunta del 18/12 des de la web.

**Límit.** No tenim `cookie.secure=true` perquè en local no hi ha HTTPS, i en producció s'hauria d'activar. La sessió viu a la memòria del backend: si es reinicia, tothom ha de tornar a entrar, i amb més d'una instància caldria compartir les sessions.

### H2. CSRF actiu amb cookie `XSRF-TOKEN` i capçalera `X-XSRF-TOKEN`

**Context.** Com que fem servir cookie de sessió, el navegador l'envia sola a cada petició, també si la petició la provoca una altra web.

**Alternatives.**
- Desactivar el CSRF, com es fa sovint en APIs REST.
- Confiar només en `SameSite=Lax`.
- El patró de doble enviament de Spring: el servidor posa el token en una cookie llegible i React el retorna en una capçalera.

**Criteri.** Desactivar-lo era deixar oberta una amenaça real amb el nostre model de sessió. `SameSite=Lax` ajuda, però depèn del navegador i no cobreix tots els casos. El patró de Spring és estàndard i només calia una funció al client (`frontend/src/api.js`) i un filtre al servidor (`CsrfCookieFilter`).

**Verificació.** Un POST sense la capçalera torna 403 i deixa una fila `ACCESS_DENIED` al registre. Amb la capçalera, funciona.

**Límit.** Després del logout, la cookie del token desapareix i el primer login següent falla amb 403 (error E1, per arreglar el 21/12). El token és llegible per JavaScript per disseny: si hi hagués un XSS, el podria llegir. Per això és important el control E08.

### H3. Contrasenyes amb BCrypt i missatge d'error únic al login

**Context.** L'enunciat demana guardar les contrasenyes amb una funció específica per a contrasenyes. A més, el login no ha de revelar quins correus existeixen.

**Alternatives.**
- SHA-256 amb sal.
- PBKDF2.
- Argon2id.
- BCrypt.

**Criteri.** SHA-256 és massa ràpid i no és una funció de contrasenyes. Argon2id és la recomanació més moderna, però a Spring necessita una dependència externa (Bouncy Castle). BCrypt ve amb Spring Security, té un cost configurable i és una opció acceptada. El login sempre respon el mateix missatge, tant si el correu no existeix com si la contrasenya és incorrecta.

**Verificació.** A `app_db.users` els hashes comencen per `$2a$10$`, i cap contrasenya es veu en clar. Amb un correu inexistent i amb una contrasenya incorrecta, la resposta és idèntica. `AuditNoSecretsTest` comprova que la contrasenya no arriba mai al registre.

**Límit.** Fem servir el cost per defecte (10). No hi ha límit d'intents ni bloqueig de compte: es pot provar contrasenyes per força bruta. Ara només queda registrat cada intent fallit (`LOGIN FAIL` amb la IP).

### H4. Màquina d'estats en una taula (`EngagementTransitions`), feta amb TDD

**Context.** R02 i R03 demanen estats interns segons el perfil, validats al servidor. Són les amenaces E02 (saltar-se un estat) i E06 (que algú sense permís canviï l'estat).

**Alternatives.**
- Un `if` per cada cas dins del servei.
- El patró State, amb una classe per estat.
- Spring Statemachine.
- Una taula: per cada estat, quin és el següent i qui el pot fer.

**Criteri.** Els `if` repartits pel servei són fàcils de deixar a mitges. El patró State i Spring Statemachine eren massa per a cinc estats en línia. La taula es llegeix d'un cop d'ull, i tot el que no hi surt es rebutja per defecte: saltar passos, tornar enrere o tocar un encàrrec tancat. El pas `SOLICITAT → ABAST_ACORDAT` només es pot fer assignant auditors, perquè no hi hagi encàrrecs acordats sense auditor.

**Verificació.** És el cicle 1 de TDD: `EngagementTransitionsTest` (12 tests), amb tres commits separats (vermell, verd i refactor). A més, les proves de `proves-api.http` per saltar estats i per canviar l'estat sense permís donen 400 i 403.

**Límit.** No es pot tornar enrere: si un informe està malament, l'encàrrec no es pot reobrir. Els canvis d'estat no guarden cap motiu escrit.

### H5. Errors en JSON genèrics i identificador de petició

**Context.** Els errors per defecte de Spring poden ensenyar la pila, noms de classes o missatges de la base.

**Alternatives.**
- Deixar els errors per defecte.
- Un `GlobalExceptionHandler` que torni sempre `{status, error, message}` amb missatges genèrics.

**Criteri.** No volem donar informació interna a qui ataca. Tots els errors tenen el mateix format, i React els mostra igual. `RequestIdFilter` posa un identificador a cada petició, que surt al log i al registre intern, i així es poden relacionar.

**Verificació.** A `application.properties` tenim `include-stacktrace=never` i `include-message=never`. Un id no numèric a l'URL donava 500 i el vam corregir perquè doni 400, sense detalls.

**Límit.** L'usuari no veu l'identificador de la petició, i si ens reporta un error és més difícil trobar-lo al log.

---

## Oscar · model i bases de dades

### O1. Dues bases de dades i dos comptes SQL amb permisos mínims

**Context.** R07 demana separar les dades de l'aplicació del registre intern. L'enunciat diu que el compte de l'aplicació no ha de poder llegir la base interna.

**Alternatives.**
- Una sola base amb una taula d'auditoria.
- Una base amb dos esquemes.
- Un fitxer de log.
- Dues bases (`app_db` i `audit_db`), cadascuna amb el seu compte.

**Criteri.** Amb dues bases i dos comptes, si algú aconseguís executar SQL amb `app_rw` (per exemple amb una injecció), no podria llegir ni esborrar el registre. `audit_w` només té `INSERT` sobre `audit_log`: no pot llegir, modificar ni esborrar. Un fitxer de log és més fàcil de manipular i de consultar malament.

**Verificació.** Els permisos són als scripts `backend/db/01_rols.sql`, `02_app_db.sql` i `03_audit_db.sql` (`REVOKE ALL ... FROM PUBLIC` i després només el que cal). Connectats amb `audit_w`, un `SELECT` sobre `audit_log` dona error de permisos. Totes les consultes són parametritzades: les de JPA i l'`INSERT` del registre amb `JdbcTemplate`.

**Límit.** `app_rw` té `DELETE` a totes les taules de l'aplicació, perquè ara mateix no ho podíem afinar més. El registre no té cap protecció d'integritat: un administrador de PostgreSQL el podria modificar.

### O2. Esquema escrit a mà i Hibernate només en mode `validate`

**Context.** Calia decidir qui crea les taules.

**Alternatives.**
- Que Hibernate les creï o les actualitzi (`ddl-auto=update`).
- Scripts SQL a mà, amb Hibernate només comprovant que les entitats hi quadren.
- Migracions amb Flyway.

**Criteri.** Amb `update`, el compte `app_rw` necessitaria permisos per crear i modificar taules, i no els ha de tenir. Amb els scripts controlem els `CHECK` (rols, estats, severitats), les claus foranes i els permisos. Flyway hauria estat millor, però era una eina més per aprendre en poc temps.

**Verificació.** El backend arrenca amb `ddl-auto=validate`. Si una entitat no quadra amb la taula, no arrenca.

**Límit.** No hi ha migracions: cada canvi d'esquema s'ha d'aplicar a mà a cada màquina.

### O3. Fitxers al disc, fora del repo, amb nom UUID

**Context.** R04 demana pujar i baixar fitxers vinculats a l'encàrrec. Calia decidir on es guarden.

**Alternatives.**
- Dins de la base, en una columna `BYTEA`.
- Al disc, amb el nom original.
- Al disc, amb un nom generat pel servidor i les metadades a la taula `files`.

**Criteri.** El nom original pot portar `../` o coincidir amb un altre fitxer: path traversal o sobreescriptura. Per això el nom al disc és un UUID, i el nom original només és una dada de la taula. El directori es configura amb `REDLINE_STORAGE_DIR` i és fora del repositori. Guardar-los a la base l'hauria fet créixer molt i alentit les còpies.

**Verificació.** `FileStorageServiceTest` comprova que un nom amb carpetes queda net, que no se sobreescriu cap fitxer (`CREATE_NEW`) i que, si falla desar les metadades, s'esborra el fitxer del disc.

**Límit.** Els endpoints per pujar i baixar (E9) hi són des del 21/12, i la baixada comprova el propietari (E04, `FileServiceTest`). Els fitxers estan en clar al disc fins que tinguem el control criptogràfic C01. Si s'esborra un encàrrec, s'esborren les metadades però no el fitxer del disc.

### O4. Validació del tipus pel contingut, mida màxima i quota

**Context.** Un usuari podria pujar un executable amb el nom `informe.pdf`, o omplir el disc.

**Alternatives.**
- Fiar-se del `Content-Type` que envia el navegador.
- Fer servir Apache Tika.
- Validar nosaltres l'extensió i els primers bytes (magic bytes).

**Criteri.** El `Content-Type` el decideix el client, i no ens en podem fiar. Tika era una dependència grossa per a quatre tipus. Ho fem nosaltres:
- L'autorització i l'informe només poden ser PDF.
- Les evidències poden ser PDF, PNG, JPEG o TXT.
- Un TXT ha de ser UTF-8 vàlid i sense bytes nuls.
- Màxim 10 MB per fitxer i 100 MB per organització.

**Verificació.** Tests de `FileStorageServiceTest`: un fitxer canviat de nom es rebutja (`CONTENT_MISMATCH`), igual que un de massa gran o un que passa la quota.

**Límit.** Un PDF de veritat pot portar contingut maliciós, i no hi ha antivirus. La quota es comprova abans de desar, i dues pujades alhora la podrien passar per poc.

### O5. Què guarda el registre intern

**Context.** El registre ha de servir per saber qui ha fet què, però no pot contenir secrets ni deixar que s'hi escriguin línies falses.

**Alternatives.**
- Guardar el cos de les peticions.
- Guardar només una acció curta, el resultat, l'usuari, l'encàrrec, el recurs i un detall curt.

**Criteri.** El cos d'una petició pot tenir contrasenyes o dades del client. Guardem `action`, `result` (OK, FAIL o DENIED), `actor_id`, `engagement_id`, `resource_id`, `request_id` i un `detail` de màxim 255 caràcters. Al `detail` hi traiem els salts de línia i els caràcters de control, perquè ningú hi pugui fer passar línies falses.

**Verificació.** `AuditServiceTest` i `AuditNoSecretsTest`. A la prova conjunta del 18/12 vam revisar les files de `audit_log`: hi havia login, logout, creació, assignació i 403.

**Límit.** Encara no es registra la creació de vulnerabilitats i comentaris (E6). Des del 21/12, els 403 sobre un encàrrec guarden l'id de l'encàrrec (E7); els altres 403 (per exemple, un client que intenta crear un encàrrec) queden sense.

### O6. Control criptogràfic C01 (decidit el 20/12)

**Context.** L'enunciat demana triar una dada i una propietat per protegir, amb una biblioteca preparada.

**Decisió.** Xifrar al disc els fitxers `INFORME` i `EVIDENCIA` per protegir-ne la confidencialitat i la integritat. Farem servir AES-GCM de Google Tink (AEAD). Com a dades associades hi posem l'id de l'encàrrec i l'id del fitxer, perquè un fitxer copiat a un altre encàrrec no es pugui desxifrar. La clau va en la variable d'entorn `REDLINE_FILE_KEYSET`, mai al repo. La dependència és `com.google.crypto.tink:tink` 1.24.0, amb la versió fixada.

**Alternatives.**
- Fer-ho nosaltres amb `javax.crypto`: fàcil equivocar-se amb el nonce.
- Xifrar la base sencera: protegeix contra un robatori de disc, però no contra algú que entri al servidor amb l'aplicació en marxa.

**Verificació prevista.** Cicle 2 de TDD: el fitxer al disc no conté el text original, un byte canviat fa fallar el desxifrat, i amb unes altres dades associades també falla.

**Límit previst.** Si es perd la clau, els fitxers no es poden recuperar. No hi ha rotació de claus. El nom original i les metadades no van xifrats.

---

## Nico · vista, vulnerabilitats i comentaris

### N1. E08: rebuig d'etiquetes HTML als comentaris

**Context.**

A partir de l'amenaça E08 de l'AA1.1, vam identificar el risc que un usuari introduís etiquetes HTML o JavaScript en els comentaris. Si aquest contingut s'interpretés com a HTML, podria provocar un atac XSS i executar codi al navegador d'altres usuaris.

**Alternatives.**

Podíem rebutjar els caràcters `<` i `>`, eliminar les etiquetes abans de guardar el comentari o utilitzar un sanititzador HTML.

**Per què.**

Vaig optar per rebutjar aquests caràcters perquè els comentaris no necessiten contingut HTML. És una solució senzilla i fàcil de controlar, sense haver d'afegir un procés de neteja que també podria tenir errors.

La validació es fa al servidor, encara que React ja mostri el contingut com a text. Això és important perquè qualsevol usuari podria saltar-se el frontend i enviar peticions directament a l'API. Per tant, la seguretat no pot dependre únicament de les comprovacions del navegador.

**Verificació.**

Ho vaig comprovar amb el test `CommentRequestE08Test` i durant la prova conjunta del 18/12. En enviar `<img src=x onerror=alert(1)>`, el servidor va rebutjar el comentari amb un error de dades no vàlides i no es va executar cap codi.

**Límit.**

La validació també rebutja usos legítims d'aquests caràcters, com ara escriure `x < y`. Acceptem aquesta limitació perquè, en el context dels comentaris de RedLine, prioritzem evitar la introducció de HTML.


### N2. Control d'accés compartit amb `EngagementAccess`

**Context.**

RedLine gestiona encàrrecs que poden contenir informació de diferents empreses. Cada usuari només ha de poder accedir als encàrrecs que li corresponen. No podem confiar en l'identificador que arriba a la URL, perquè un usuari podria modificar-lo per intentar consultar informació d'un altre encàrrec.

**Alternatives.**

Una opció era repetir les comprovacions de permisos dins de cada servei. De fet, Hamza havia utilitzat aquest enfocament a R02 amb la seva pròpia funció `canSee`.

**Per què.**

Vaig optar per utilitzar `EngagementAccess` com a classe compartida per centralitzar les comprovacions. Així evitem repetir codi i reduïm el risc que diferents serveis acabin aplicant regles de permisos diferents.

La classe comprova els permisos utilitzant la identitat de la sessió i les dades de l'encàrrec emmagatzemades al servidor, no l'identificador com a prova d'autorització.

També distingim entre dos casos: si l'encàrrec no existeix, retornem `404`; si existeix però l'usuari no hi té accés, retornem `403`. Aquesta distinció facilita identificar el motiu del rebuig des del client, però també revela si un identificador correspon a un recurs existent. És un risc d'exposició d'informació que acceptem en el disseny actual de l'API.

**Verificació.**

Durant la prova conjunta del 18/12 vam provar l'accés amb diferents comptes. L'auditor va intentar consultar i modificar un encàrrec que no tenia assignat, mentre que `client2`, de l'Empresa B, va intentar accedir a informació de l'Empresa A.

En tots dos casos, el servidor va retornar `403` i va impedir les operacions.

**Límit.**

Fins al 21/12 hi havia dues implementacions del control d'accés: la de R02, amb `canSee`, i la de R03, amb `EngagementAccess`. El 21/12 l'Hamza va fer que R02 també fes servir `EngagementAccess`, i ara hi ha una sola regla per a tot l'encàrrec.


### N3. Gestió de la cookie i del CSRF des de React

**Context.**

RedLine utilitza sessions gestionades pel servidor per identificar els usuaris. El navegador conserva una cookie de sessió `HttpOnly`, que JavaScript no pot llegir. A més, utilitzem protecció CSRF mitjançant una segona cookie, `XSRF-TOKEN`.

**Alternatives.**

Podíem gestionar les peticions sense separar les dues cookies, però això implicaria exposar la cookie de sessió a JavaScript o no disposar del mecanisme necessari per enviar el token CSRF. També podíem configurar el frontend i el backend en orígens diferents, però això complicaria la gestió de les cookies durant el desenvolupament.

**Per què.**

He mantingut la separació entre les dues cookies perquè tenen funcions diferents. La cookie de sessió és `HttpOnly` per impedir-ne l'accés des de JavaScript. En canvi, `XSRF-TOKEN` ha de ser accessible des del frontend perquè `api.js` pugui llegir-ne el valor i copiar-lo a la capçalera `X-XSRF-TOKEN` en les peticions que modifiquen informació.

Per simplificar la comunicació durant el desenvolupament, utilitzem el proxy de Vite, que redirigeix les peticions de `/api` al backend del port `8080`. Això permet treballar amb les cookies sense haver de gestionar diferents orígens constantment.

**Verificació.**

Durant la prova del 18/12 vam detectar l'error **E1**: després de tancar sessió, el primer intent de tornar a iniciar-la retornava `403`, mentre que el segon funcionava.

La causa identificada va ser que el logout eliminava la cookie `XSRF-TOKEN`. Per tant, el primer login s'enviava sense el token necessari. La resposta `403` generava un token nou i permetia que el segon intent funcionés.

**Límit.**

L'E1 es va corregir el 20/12: abans del `POST` de login, `api.js` fa una petició `GET` a `/api/auth/me` per obtenir una nova cookie CSRF. Depèn del client: si algú crida l'API sense aquest pas, el primer login després de sortir continua donant `403`.

A més, la configuració actual està pensada per al desenvolupament local. Abans de desplegar en producció caldrà activar `cookie.secure=true` a `application.properties`, de manera que les cookies només es transmetin mitjançant HTTPS.

### N4. React amb Vite i proxy cap a l'API

**Context.** L'enunciat diu que React no pot accedir directament a les bases ni al directori de fitxers. Tot ha de passar per l'API.

**Alternatives.**
- Servir React des de Spring.
- Dos orígens diferents amb CORS.
- El proxy de Vite: el navegador només veu `localhost:5173`, i `/api` es redirigeix al backend.

**Criteri.** Amb el proxy, el navegador ho veu tot com un sol origen. Les cookies de sessió i de CSRF funcionen sense haver d'obrir CORS, que és una configuració fàcil de fer massa permissiva. React només fa `fetch('/api/...')` amb `credentials: 'include'`.

**Verificació.** A la prova conjunta del 18/12, tot el recorregut (login, llista, demanar, assignar, vulnerabilitats i comentaris) va funcionar des de `localhost:5173`.

**Límit.** El proxy de Vite només existeix en desenvolupament. Per a la release cal posar la build de React dins de Spring o darrere d'un proxy, i és el que hem de resoldre per a la build.

### N5. Començar la web amb dades de prova

**Context.** Els primers dies el backend encara no tenia endpoints, i no volíem esperar.

**Alternatives.**
- Esperar el backend.
- Fer la web amb dades falses (`mockData.js`) seguint `docs/contracte-api.md`, i canviar-les per crides reals quan hi fossin.

**Criteri.** Així podíem treballar en paral·lel. El contracte de l'API era el punt en comú.

**Verificació.** Quan van arribar els endpoints, el canvi a crides reals va ser petit, perquè les dades tenien el mateix format.

**Límit.** Amb les dades falses no es veuen els problemes de sessió i CSRF. L'error E1 no el vam trobar fins que vam provar amb el backend de veritat.

### N6. Qui pot crear vulnerabilitats

**Context.** Les vulnerabilitats són el resultat de l'auditoria i només les ha de poder crear qui la fa.

**Criteri.** Només l'AUDITOR assignat a l'encàrrec. Validem al servidor la severitat (valor fix) i la mida dels camps (2000 caràcters la descripció i la recomanació, 200 el sistema afectat).

**Verificació.** Un client que intenta crear una vulnerabilitat rep 403. A la prova conjunta, l'auditor en va crear una a l'encàrrec que tenia assignat.

**Límit.** Des del 21/12 només es poden crear si l'encàrrec és `EN_EXECUCIO` (E2, `VulnerabilityServiceE2Test`). Encara no es poden marcar com a arreglades (E8).

---

---

## Decisions d'equip

### D1. Branques i revisió

**Context.** Som tres i tocàvem fitxers compartits (`application.properties`, `pom.xml`).

**Alternatives.**
- Treballar tots a `develop`.
- Una branca `feature/...` per persona, PR cap a `develop` i un integrador que revisa i fa el merge.

**Criteri.** Amb una branca per persona, cada aportació és identificable i `develop` sempre compila. L'Hamza fa de revisor i integrador. `main` només rebrà la release.

**Verificació.** Les PR de la #9 a la #24 estan fusionades a `develop` amb merge commit.

**Límit.** Al principi vam enviar coses a `main` sense voler i vam esborrar una branca que vam haver de recuperar (`docs/estat-fites.md`, secció 9). Si l'integrador no hi és, les PR s'acumulen.

### D2. Res de secrets al repositori

**Context.** El repositori és públic.

**Criteri.** Les contrasenyes de les bases (`APP_DB_PASSWORD`, `AUDIT_DB_PASSWORD`) i la dels comptes de mostra (`REDLINE_SEED_PASSWORD`) van en variables d'entorn. Els comptes de mostra només es creen amb el perfil `dev`. El `.gitignore` exclou `.env`, `target`, `node_modules` i el directori de fitxers.

**Verificació.** Hem revisat les PR perquè no hi hagi cap valor real. El backend no arrenca si falta una variable.

**Límit.** Cadascú ha de configurar les variables al seu ordinador. Per facilitar-ho, farem un `.env.example` (sense valors reals) i un `docker-compose.yml`.
