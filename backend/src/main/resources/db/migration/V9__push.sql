-- Notificaciones push: el par de claves VAPID (una sola fila, la genera el backend) y los equipos suscriptos.
CREATE TABLE push_clave (
    id       INT            PRIMARY KEY,
    publica  NVARCHAR(100)  NOT NULL,
    privada  NVARCHAR(60)   NOT NULL
);
CREATE TABLE push_suscripcion (
    id        BIGINT IDENTITY(1,1) PRIMARY KEY,
    username  NVARCHAR(150)  NOT NULL,
    endpoint  NVARCHAR(700)  NOT NULL,
    p256dh    NVARCHAR(100)  NOT NULL,
    auth      NVARCHAR(40)   NOT NULL,
    CONSTRAINT uq_push_suscripcion_endpoint UNIQUE (endpoint)
);
