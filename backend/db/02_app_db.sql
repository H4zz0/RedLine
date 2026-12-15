-- Executa aquest fitxer connectat a la base de dades "app_db".
-- Crea les taules i dona permisos minims a app_rw.

CREATE TABLE organizations (
  id   BIGSERIAL PRIMARY KEY,
  name VARCHAR(120) NOT NULL UNIQUE,
  type VARCHAR(10) NOT NULL CHECK (type IN ('CLIENT','CONSULTORA'))
);

CREATE TABLE users (
  id              BIGSERIAL PRIMARY KEY,
  organization_id BIGINT NOT NULL REFERENCES organizations(id),
  email           VARCHAR(150) NOT NULL UNIQUE,
  password_hash   VARCHAR(100) NOT NULL,
  role            VARCHAR(10) NOT NULL CHECK (role IN ('CLIENT','AUDITOR','ADMIN')),
  created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE engagements (
  id            BIGSERIAL PRIMARY KEY,
  client_org_id BIGINT NOT NULL REFERENCES organizations(id),
  created_by    BIGINT NOT NULL REFERENCES users(id),
  audit_type    VARCHAR(60) NOT NULL,
  systems       VARCHAR(500) NOT NULL,
  start_date    DATE,
  end_date      DATE,
  status        VARCHAR(20) NOT NULL DEFAULT 'SOLICITAT'
                CHECK (status IN ('SOLICITAT','ABAST_ACORDAT','EN_EXECUCIO','INFORME_LLIURAT','TANCAT')),
  created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE engagement_auditors (
  engagement_id BIGINT NOT NULL REFERENCES engagements(id) ON DELETE CASCADE,
  auditor_id    BIGINT NOT NULL REFERENCES users(id),
  PRIMARY KEY (engagement_id, auditor_id)
);

CREATE TABLE vulnerabilities (
  id              BIGSERIAL PRIMARY KEY,
  engagement_id   BIGINT NOT NULL REFERENCES engagements(id) ON DELETE CASCADE,
  reported_by     BIGINT NOT NULL REFERENCES users(id),
  description     VARCHAR(2000) NOT NULL,
  severity        VARCHAR(10) NOT NULL CHECK (severity IN ('BAIXA','MITJANA','ALTA','CRITICA')),
  affected_system VARCHAR(200) NOT NULL,
  recommendation  VARCHAR(2000) NOT NULL,
  fix_status      VARCHAR(10) NOT NULL DEFAULT 'OBERTA' CHECK (fix_status IN ('OBERTA','ARREGLADA')),
  created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE comments (
  id            BIGSERIAL PRIMARY KEY,
  engagement_id BIGINT NOT NULL REFERENCES engagements(id) ON DELETE CASCADE,
  author_id     BIGINT NOT NULL REFERENCES users(id),
  body          VARCHAR(2000) NOT NULL,
  created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE files (
  id            BIGSERIAL PRIMARY KEY,
  engagement_id BIGINT NOT NULL REFERENCES engagements(id) ON DELETE CASCADE,
  kind          VARCHAR(12) NOT NULL CHECK (kind IN ('AUTORITZACIO','EVIDENCIA','INFORME')),
  internal_name UUID NOT NULL UNIQUE,
  original_name VARCHAR(255) NOT NULL,
  mime_type     VARCHAR(100) NOT NULL,
  size_bytes    BIGINT NOT NULL CHECK (size_bytes > 0),
  sha256        CHAR(64) NOT NULL,
  uploaded_by   BIGINT NOT NULL REFERENCES users(id),
  created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_eng_client ON engagements(client_org_id);
CREATE INDEX idx_vuln_eng   ON vulnerabilities(engagement_id);
CREATE INDEX idx_files_eng  ON files(engagement_id);
CREATE INDEX idx_comm_eng   ON comments(engagement_id);

-- Permisos minims: nomes el que l'aplicacio necessita.
REVOKE ALL ON DATABASE app_db FROM PUBLIC;
GRANT CONNECT ON DATABASE app_db TO app_rw;
GRANT USAGE ON SCHEMA public TO app_rw;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO app_rw;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO app_rw;
