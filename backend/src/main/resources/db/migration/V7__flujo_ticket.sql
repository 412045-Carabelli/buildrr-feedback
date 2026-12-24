-- Trabajo de los agentes sobre un ticket: quién lo resuelve y en qué etapa está.
CREATE TABLE flujo_ticket (
  ticket_id BIGINT NOT NULL PRIMARY KEY REFERENCES ticket(id),
  modo NVARCHAR(20) NOT NULL,
  etapa NVARCHAR(20) NOT NULL,
  intento INT NOT NULL DEFAULT 0,
  plan_trabajo NVARCHAR(MAX) NULL,
  nota NVARCHAR(MAX) NULL,
  pr_url NVARCHAR(300) NULL,
  rama NVARCHAR(150) NULL,
  merge_develop NVARCHAR(64) NULL,
  tokens_entrada BIGINT NOT NULL DEFAULT 0,
  tokens_salida BIGINT NOT NULL DEFAULT 0,
  actualizado_en DATETIME2 NOT NULL DEFAULT GETDATE()
);

-- Cola de corridas: una a la vez por carril, en el orden en que se decidió.
CREATE TABLE flujo_trabajo (
  id BIGINT NOT NULL PRIMARY KEY IDENTITY(1,1),
  ticket_id BIGINT NOT NULL REFERENCES ticket(id),
  carril NVARCHAR(10) NOT NULL,
  workflow NVARCHAR(60) NOT NULL,
  intento INT NOT NULL,
  accion NVARCHAR(10) NULL,
  rama NVARCHAR(150) NULL,
  merge_develop NVARCHAR(64) NULL,
  lanzado_en DATETIME2 NULL
);

-- Comentarios de los agentes y respuestas a ellos: solo los ven los admins.
ALTER TABLE comentario ADD interno BIT NOT NULL DEFAULT 0;
