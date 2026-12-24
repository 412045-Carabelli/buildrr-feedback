-- Lo que informan las corridas y el agente comercial: consumo de tokens y en qué anda cada uno.
CREATE TABLE flujo_evento (
    id              BIGINT IDENTITY(1,1) PRIMARY KEY,
    agente          NVARCHAR(30)  NOT NULL,
    evento          NVARCHAR(10)  NOT NULL,
    tarea           NVARCHAR(100) NULL,
    tokens_entrada  BIGINT        NOT NULL DEFAULT 0,
    tokens_salida   BIGINT        NOT NULL DEFAULT 0,
    uso_5h          DECIMAL(5,1)  NULL,
    uso_7d          DECIMAL(5,1)  NULL,
    creado_en       DATETIME2     NOT NULL
);
CREATE INDEX ix_flujo_evento_creado ON flujo_evento (creado_en);
