#!/bin/sh
# Primer arrencada del contenidor: crea els dos comptes, les dues bases i les taules.
# Fa servir els mateixos SQL que la instal.lacio a ma (01, 02 i 03), aixi nomes hi ha un esquema.
# Les contrasenyes arriben com a variables de psql (:'...'), aixi no es poden colar dins l'SQL.
set -e

psql -v ON_ERROR_STOP=1 -U postgres -d postgres -f /redline-db/01_rols.sql
psql -v ON_ERROR_STOP=1 -U postgres -d postgres \
     -v app_pw="$APP_DB_PASSWORD" -v audit_pw="$AUDIT_DB_PASSWORD" <<'SQL'
ALTER ROLE app_rw  PASSWORD :'app_pw';
ALTER ROLE audit_w PASSWORD :'audit_pw';
CREATE DATABASE app_db;
CREATE DATABASE audit_db;
SQL

psql -v ON_ERROR_STOP=1 -U postgres -d app_db   -f /redline-db/02_app_db.sql
psql -v ON_ERROR_STOP=1 -U postgres -d audit_db -f /redline-db/03_audit_db.sql
