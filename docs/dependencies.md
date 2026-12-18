# Revisió de dependències

Data de la revisió: 18 de desembre de 2026.
Ho he mirat amb `npm audit`, el `package-lock.json` i `mvnw dependency:list`.

## Frontend

Totes les versions estan fixades al `package.json`, sense `^`.
També hi ha un `.npmrc` amb `save-exact=true`. Així `npm install` no torna a posar `^`.

| Paquet | Versió | Per a què |
|---|---|---|
| react | 19.3.1 | La web |
| react-dom | 19.3.1 | Pintar React al navegador |
| vite | 8.4.3 | Servidor de desenvolupament i build |
| @vitejs/plugin-react | 6.3.1 | Fer servir React amb Vite |
| oxlint | 1.98.0 | Revisar el codi (lint) |
| @types/react | 19.3.4 | Tipus per a l'editor |
| @types/react-dom | 19.3.0 | Tipus per a l'editor |

Resultat de `npm audit` el 18-12-2026: 25 paquets revisats, 0 vulnerabilitats.

Quan les vaig fixar vaig veure que dues ja havien pujat sense que ningú ho decidís.
`@types/react` va passar de 19.3.3 a 19.3.4 i `oxlint` de 1.97.0 a 1.98.0.
És just el que passa amb el `^`, i per això les hem fixat.

## Backend

Spring Boot porta les versions de totes les llibreries fixades al `pom.xml` (starter parent).

| Llibreria | Versió |
|---|---|
| Spring Boot | 4.1.3 |
| Spring Security | 7.1.3 |
| Spring Framework | 7.0.11 |
| Hibernate ORM | 7.4.15.Final |
| Hibernate Validator | 9.1.6.Final |
| Tomcat | 11.0.27 |
| Jackson databind | 3.1.8 |
| HikariCP | 7.0.2 |
| Driver de PostgreSQL | 42.7.14 |

## Entorn

| Peça | AA1.1 | Ara |
|---|---|---|
| React | 19.3.0 | 19.3.1 |
| Spring Boot | 4.1.2 | 4.1.3 |
| Java | Temurin 25 | OpenJDK 25.0.5.1 (al meu equip, Arch Linux) |
| PostgreSQL | 18.6 | 18.7 (al meu equip) |
| Node | - | 26.15.0 |

La versió de Java és la mateixa (25), però al meu equip no és la distribució Temurin.

## Avisos de Spring Security

A l'AA1.1 vam revisar tres avisos. Ara els he tornat a mirar amb la versió que fem servir.

| CVE | Què és | Versions afectades | Ens afecta? |
|---|---|---|---|
| CVE-2026-41707 | Repetició de proves DPoP | 6.5.0 a 6.5.11, 7.0.0 a 7.0.6, 7.1.0 | No. Fem servir la 7.1.3 i no fem servir DPoP. |
| CVE-2026-47841 | Saltar-se la verificació d'usuari amb passkeys | 6.4.0 a 6.4.18, 6.5.0 a 6.5.11, 7.0.0 a 7.0.6, 7.1.0 | No. Fem servir la 7.1.3, i no fem servir passkeys ni sessions a Redis o JDBC. |
| CVE-2026-47877 | XSS a la pàgina de consentiment de l'Authorization Server | 7.0.0 a 7.0.6, 7.1.0 | No. Fem servir la 7.1.3 i no fem servir l'Authorization Server. |

També he trobat un avís crític posterior, el CVE-2026-59270.
És del servidor LDAP integrat i afecta fins a la 7.1.0. Es corregeix a la 7.1.1.
Tampoc ens afecta. Fem servir la 7.1.3 i no fem servir LDAP.

Fonts: els avisos oficials de https://spring.io/security.

## Incerteses

- Les fonts no sempre coincideixen en quina versió corregeix cada avís. Ens hem guiat per spring.io.
- Cada membre del grup té el seu entorn. Les versions de Java i PostgreSQL poden canviar una mica d'un equip a l'altre.

## Què cal fer

- Mirar la llista d'avisos de spring.io cada vegada que pugem la versió de Spring Boot.
- Passar `npm audit` abans de cada entrega.
- Repetir aquesta revisió abans del tancament tècnic del 30 de desembre.