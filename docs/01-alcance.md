# Alcance

## Qué se construye

- Alta de tickets por parte de Pablo: tipo (BUG o FUNCION_NUEVA), producto afectado
  (SGO o FRESCO), título, descripción, adjuntos (fotos, videos, documentos).
- Selector de aplicación persistente en el navbar (`usuario_aplicacion`
  decide qué opciones ve cada usuario) — determina a qué producto se cargan
  los bugs nuevos y qué tickets se ven en el dashboard.
- Ciclo de vida del ticket: NUEVO → EN_PROGRESO → TESTING → COMPLETADO, con
  ANULADO como salida desde cualquier estado no terminal y reapertura
  (COMPLETADO → NUEVO) con confirmación del usuario. Desde TESTING se puede
  volver a EN_PROGRESO si algo no funciona (ver
  [03-ciclo-de-vida.md](03-ciclo-de-vida.md)).
- Edición de los datos de carga (título, módulo, fecha, descripción) por quien
  creó el ticket o un admin del producto — no se puede editar un ticket
  anulado, y no se reasignan tipo/producto.
- Gestión del estado del lado admin (Gino): cambiar estado, adjuntar captura de
  "así quedó" cuando corresponde, agregar una nota visible para Pablo.
- Registro de horas por ticket (número simple, sin tipos de hora ni contratos),
  para saber cuánto se consumió del contrato de 10 hs/mes de Pablo. Vista de
  acumulado mensual, sin lógica de facturación ni alertas automáticas por ahora.
- Vista de Pablo: sus tickets, estado actual, notas/capturas que dejó el admin,
  horas consumidas en el mes en curso.
- Vista admin: listado/kanban por estado, filtro por producto y tipo, cambio de
  estado, carga de horas, adjuntar capturas.

## Qué queda explícitamente afuera (por ahora)

- Contratos formales, tipos de hora, tarifas, facturación.
- Notificaciones automáticas (email/push) al cambiar de estado.
- Hilos/respuestas o chat en tiempo real dentro del ticket — hay una lista
  plana de comentarios (tabla `comentario`, texto enriquecido), sin respuestas
  anidadas, edición, menciones ni notificaciones.
- Roles genéricos/configurables desde una UI — el control de acceso es
  `usuario_aplicacion` (CLIENTE/ADMIN por producto, ver
  [02-modelo-datos.md](02-modelo-datos.md)), seedeado a mano por migración.
  Tres actores fijos hoy: Pablo (cliente de SGO), la dueña de FrezCo (cliente
  de FrezCo) y Gino (admin de ambos). Sin pantalla para que un admin le dé
  acceso a alguien nuevo — se agrega con una fila en la base.
- Priorización/SLA.
- Búsqueda o reportes avanzados.

## Decisiones pendientes de confirmar con Pablo

- Tamaño máximo de adjuntos (video pesa) y formatos aceptados.
- Si además de SGO/FRESCO va a hacer falta un tercer "producto" en el futuro.
