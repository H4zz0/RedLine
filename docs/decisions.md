## 1. E08. Rebuig d'etiquetes HTML als comentaris

### Context

A partir de l'amenaça E08 de l'AA1.1, vam identificar el risc que un usuari introduís etiquetes HTML o JavaScript en els comentaris. Si aquest contingut s'interpretés com a HTML, podria provocar un atac XSS i executar codi al navegador d'altres usuaris.

### Alternatives

Podíem rebutjar els caràcters `<` i `>`, eliminar les etiquetes abans de guardar el comentari o utilitzar un sanititzador HTML.

### Per què

Vaig optar per rebutjar aquests caràcters perquè els comentaris no necessiten contingut HTML. És una solució senzilla i fàcil de controlar, sense haver d'afegir un procés de neteja que també podria tenir errors.

La validació es fa al servidor, encara que React ja mostri el contingut com a text. Això és important perquè qualsevol usuari podria saltar-se el frontend i enviar peticions directament a l'API. Per tant, la seguretat no pot dependre únicament de les comprovacions del navegador.

### Verificació

Ho vaig comprovar amb el test `CommentRequestE08Test` i durant la prova conjunta del 18/12. En enviar `<img src=x onerror=alert(1)>`, el servidor va rebutjar el comentari amb un error de dades no vàlides i no es va executar cap codi.

### Límit

La validació també rebutja usos legítims d'aquests caràcters, com ara escriure `x < y`. Acceptem aquesta limitació perquè, en el context dels comentaris de RedLine, prioritzem evitar la introducció de HTML.

---

## 2. Control d'accés compartit amb `EngagementAccess`

### Context

RedLine gestiona encàrrecs que poden contenir informació de diferents empreses. Cada usuari només ha de poder accedir als encàrrecs que li corresponen. No podem confiar en l'identificador que arriba a la URL, perquè un usuari podria modificar-lo per intentar consultar informació d'un altre encàrrec.

### Alternatives

Una opció era repetir les comprovacions de permisos dins de cada servei. De fet, Hamza havia utilitzat aquest enfocament a R02 amb la seva pròpia funció `canSee`.

### Per què

Vaig optar per utilitzar `EngagementAccess` com a classe compartida per centralitzar les comprovacions. Així evitem repetir codi i reduïm el risc que diferents serveis acabin aplicant regles de permisos diferents.

La classe comprova els permisos utilitzant la identitat de la sessió i les dades de l'encàrrec emmagatzemades al servidor, no l'identificador com a prova d'autorització.

També distingim entre dos casos: si l'encàrrec no existeix, retornem `404`; si existeix però l'usuari no hi té accés, retornem `403`. Aquesta distinció facilita identificar el motiu del rebuig des del client, però també revela si un identificador correspon a un recurs existent. És un risc d'exposició d'informació que acceptem en el disseny actual de l'API.

### Verificació

Durant la prova conjunta del 18/12 vam provar l'accés amb diferents comptes. L'auditor va intentar consultar i modificar un encàrrec que no tenia assignat, mentre que `client2`, de l'Empresa B, va intentar accedir a informació de l'Empresa A.

En tots dos casos, el servidor va retornar `403` i va impedir les operacions.

### Límit

Actualment tenim dues implementacions del control d'accés: la de R02, amb `canSee`, i la de R03, amb `EngagementAccess`. Funcionen, però dupliquen responsabilitats. La unificació d'aquestes comprovacions queda pendent.

---

## 3. Gestió de la cookie i del CSRF des de React

### Context

RedLine utilitza sessions gestionades pel servidor per identificar els usuaris. El navegador conserva una cookie de sessió `HttpOnly`, que JavaScript no pot llegir. A més, utilitzem protecció CSRF mitjançant una segona cookie, `XSRF-TOKEN`.

### Alternatives

Podíem gestionar les peticions sense separar les dues cookies, però això implicaria exposar la cookie de sessió a JavaScript o no disposar del mecanisme necessari per enviar el token CSRF. També podíem configurar el frontend i el backend en orígens diferents, però això complicaria la gestió de les cookies durant el desenvolupament.

### Per què

He mantingut la separació entre les dues cookies perquè tenen funcions diferents. La cookie de sessió és `HttpOnly` per impedir-ne l'accés des de JavaScript. En canvi, `XSRF-TOKEN` ha de ser accessible des del frontend perquè `api.js` pugui llegir-ne el valor i copiar-lo a la capçalera `X-XSRF-TOKEN` en les peticions que modifiquen informació.

Per simplificar la comunicació durant el desenvolupament, utilitzem el proxy de Vite, que redirigeix les peticions de `/api` al backend del port `8080`. Això permet treballar amb les cookies sense haver de gestionar diferents orígens constantment.

### Verificació

Durant la prova del 18/12 vam detectar l'error **E1**: després de tancar sessió, el primer intent de tornar a iniciar-la retornava `403`, mentre que el segon funcionava.

La causa identificada va ser que el logout eliminava la cookie `XSRF-TOKEN`. Per tant, el primer login s'enviava sense el token necessari. La resposta `403` generava un token nou i permetia que el segon intent funcionés.

### Límit

La correcció de l'E1 encara està pendent. La solució prevista és fer una petició `GET` a `/api/auth/me` abans del `POST` de login, per obtenir una nova cookie CSRF. Encara no està implementada i, per tant, el problema continua existint.

A més, la configuració actual està pensada per al desenvolupament local. Abans de desplegar en producció caldrà activar `cookie.secure=true` a `application.properties`, de manera que les cookies només es transmetin mitjançant HTTPS.