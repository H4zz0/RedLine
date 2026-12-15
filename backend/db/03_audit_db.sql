-- Executa aquest fitxer connectat a la base de dades "audit_db".
-- Registre intern: nomes es pot ESCRIURE, mai llegir ni modificar des de l'aplicacio.

CREATE TABLE audit_log (
  id            BIGSERIAL PRIMARY KEY,
  ts            TIMESTAMPTZ NOT NULL DEFAULT now(),
  request_id    UUID NOT NULL,
  action        VARCHAR(40) NOT NULL,
  result        VARCHAR(10) NOT NULL CHECK (result IN ('OK','FAIL','DENIED')),
  actor_id      BIGINT,
  engagement_id BIGINT,
  resource_id   BIGINT,
  detail        VARCHAR(255)
);

CREATE INDEX idx_audit_ts ON audit_log(ts);

REVOKE ALL ON DATABASE audit_db FROM PUBLIC;
GRANT CONNECT ON DATABASE audit_db TO audit_w;
GRANT USAGE ON SCHEMA public TO audit_w;
GRANT INSERT ON audit_log TO audit_w;
GRANT USAGE ON SEQUENCE audit_log_id_seq TO audit_w;
