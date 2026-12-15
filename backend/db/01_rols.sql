-- Executa aquest fitxer connectat a la base de dades "postgres".
-- Crea els dos usuaris (rols) de l'aplicacio SENSE contrasenya.
-- La contrasenya la poses tu a ma a pgAdmin (veure la guia), mai en un fitxer.

CREATE ROLE app_rw  LOGIN;
CREATE ROLE audit_w LOGIN;
