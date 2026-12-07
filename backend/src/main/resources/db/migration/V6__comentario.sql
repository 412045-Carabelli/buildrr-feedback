-- Comentarios planos del ticket (sin hilos ni respuestas): quién, cuándo y
-- contenido en HTML del editor (Quill), mismo formato que ticket.descripcion.
CREATE TABLE comentario (
  id BIGINT NOT NULL PRIMARY KEY IDENTITY(1,1),
  ticket_id BIGINT NOT NULL REFERENCES ticket(id),
  contenido NVARCHAR(MAX) NOT NULL,
  creado_por NVARCHAR(100) NOT NULL,
  creado_en DATETIME2 NOT NULL DEFAULT GETDATE()
);

CREATE INDEX idx_comentario_ticket ON comentario(ticket_id);
