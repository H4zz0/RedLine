# Contracte de l'API · RedLine

Base: `/api`. Format: JSON. Sessió amb cookie HttpOnly (la posa el servidor).
React crida sempre amb `credentials: 'include'`, i el proxy de desenvolupament (Vite) envia `/api` cap al backend (port 8080), així tot és el mateix origen.
CSRF: si el servidor activa un token, el posa a la cookie `XSRF-TOKEN` i React el copia a la capçalera `X-XSRF-TOKEN` en les peticions que no són GET (el `api.js` inicial ja ho fa).

## Format d'error (tots els errors)

    { "status": 403, "error": "FORBIDDEN", "message": "No tens permís" }

Codis: 400 dades no vàlides, 401 sense sessió, 403 sense permís, 404 no existeix.
Els missatges d'error no revelen mai detalls interns (ni SQL, ni rutes, ni piles d'errors).

## Valors fixos

- `role`: `CLIENT`, `AUDITOR`, `ADMIN`
- `status` de l'encàrrec: `SOLICITAT`, `ABAST_ACORDAT`, `EN_EXECUCIO`, `INFORME_LLIURAT`, `TANCAT`
- `severity`: `BAIXA`, `MITJANA`, `ALTA`, `CRITICA`
- `fixStatus`: `OBERTA`, `ARREGLADA`

## PRIMER TALL (dilluns 14 – dimecres 16)

### POST /api/auth/login

Entrada:

    { "email": "client@redline.test", "password": "..." }

200:

    { "id": 1, "email": "client@redline.test", "role": "CLIENT",
      "organizationId": 2, "organizationName": "Empresa A" }

401: credencials incorrectes (el mateix missatge si el correu no existeix i si la contrasenya és errònia).

### POST /api/auth/logout

204, sense cos. Tanca la sessió.

### GET /api/auth/me

200: el mateix cos que el login. 401 si no hi ha sessió.

### GET /api/engagements

Qui el crida determina què veu (ho decideix el servidor, mai el navegador):

- `CLIENT`: només els encàrrecs de la seva organització
- `AUDITOR`: només els que té assignats
- `ADMIN`: tots

200:

    [
      { "id": 1, "clientOrganizationName": "Empresa A",
        "auditType": "Pentest web", "systems": "app.empresa-a.test",
        "status": "SOLICITAT", "startDate": "2027-01-15", "endDate": "2027-01-30" }
    ]

401 sense sessió. Llista buida `[]` si no n'hi ha cap.

## SEGON TALL (dijous 17) · ESBORRANY, es tanca dijous al matí

### POST /api/engagements   (CLIENT)

    { "auditType": "Pentest web", "systems": "app.empresa-a.test",
      "startDate": "2027-01-15", "endDate": "2027-01-30" }

201: l'encàrrec creat, en estat `SOLICITAT`. 400 si falten dades. 403 si no és CLIENT.

### PUT /api/engagements/{id}/auditors   (només ADMIN)

    { "auditorIds": [3] }

200: l'encàrrec, ara en estat `ABAST_ACORDAT`. 403 si no és ADMIN (**amenaça E06**). 404 si no existeix. 400 si l'encàrrec ja no és `SOLICITAT` o algun id no és d'un auditor; el rebuig queda al registre com a `ENGAGEMENT_ASSIGN` amb resultat `FAIL`.

### PUT /api/engagements/{id}/status

    { "status": "EN_EXECUCIO" }

200 si el canvi és vàlid per a aquest perfil i aquest estat (**amenaça E02**); 400 si no ho és, i la base de dades no canvia.

### GET /api/engagements/{id}/vulnerabilities

200: llista de vulnerabilitats de l'encàrrec (només si l'usuari hi té accés).

### POST /api/engagements/{id}/vulnerabilities   (AUDITOR assignat)

    { "description": "...", "severity": "ALTA",
      "affectedSystem": "app.empresa-a.test", "recommendation": "..." }

201: la vulnerabilitat creada (`fixStatus` = `OBERTA`).

### GET i POST /api/engagements/{id}/comments

POST entrada `{ "body": "text" }`. El text es guarda i es mostra sempre **com a text**, mai com a HTML (**amenaça E08**).

### GET /api/users?role=AUDITOR   (només ADMIN)

200: llista `[ { "id": 3, "email": "auditor@redline.test" } ]` ordenada per correu. Mai el hash ni altres dades. 403 si no és ADMIN. 400 si el rol no existeix. Serveix perquè l'admin triï els auditors d'un desplegable (E5).

## Comptes de mostra (només perfil `dev`, els crea el backend en arrencar)

| Correu | Perfil | Organització |
|---|---|---|
| client@redline.test | CLIENT | Empresa A |
| client2@redline.test | CLIENT | Empresa B |
| auditor@redline.test | AUDITOR | Consultora |
| admin@redline.test | ADMIN | Consultora |

La contrasenya de mostra no va mai al repositori: es llegeix d'una variable d'entorn.
