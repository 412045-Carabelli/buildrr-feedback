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
