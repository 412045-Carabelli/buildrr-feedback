# Agentes

Se manejan desde el ticket (panel **Agentes**, solo admin, tickets de SGO). No usan issues.
Corren en GitHub Actions de este repo y modifican el código de `sistema-gestion-obras`.

| En el ticket | Qué pasa |
|---|---|
| Agentes / Agentes + tester | Analista y experto en obra dejan preguntas o un plan |
| Aprobar plan | Desarrollo, compilación, tests y pull request (con tester: además prueba en dev) |
| Aprobar desarrollo | Merge a `main`, publica imágenes y el ticket pasa a Testing |
| Rechazar y rehacer | Con el motivo, se descarta lo anterior y se vuelve a hacer |
| Lo hago yo | Se descarta lo pendiente y los agentes no tocan más el ticket |

Los tickets entran en una **cola** en el orden en que decidís: corre un análisis o desarrollo a la vez.
Aprobar y descartar van por otro carril, así no esperan a que termine un desarrollo.

Los comentarios de los agentes y tus respuestas son **internos**: el cliente no los ve. El panel y las marcas
Analizado / Desarrollado / Entregado de la lista también son solo para admin.

El deploy a producción sale solo al publicar las imágenes de `main` (secret `DOKPLOY_WEBHOOK`).

## Activación (una vez)

1. Dokploy → app de soporte → `FLUJO_GITHUB_TOKEN`: token fine-grained solo de `buildrr-feedback`, permiso **Actions: Read and write**.
2. Secretos de Actions en `buildrr-feedback`:
   - `SGO_TOKEN`: token fine-grained solo de `sistema-gestion-obras`: **Contents**, **Pull requests** y **Actions** en Read and write.
   - `CLAUDE_CODE_OAUTH_TOKEN`
   - `FEEDBACK_EMAIL`, `FEEDBACK_PASSWORD` (usuario admin de SGO en el tracker)
   - Para el tester: `VPS_HOST`, `VPS_USER`, `VPS_SSH_KEY`, `VPS_KNOWN_HOSTS`, `SGO_DEV_EMAIL`, `SGO_DEV_PASSWORD`
3. Desplegar el sistema de tickets (la migración V7 corre sola).

## La oficina

`/oficina` (solo admin) muestra quién trabaja, los tickets abiertos y los tokens por día. Sale de la cola
y de `POST /api/tickets/oficina/eventos`: las corridas informan consumo, y el agente comercial
(repo `sistema-gestion-obras`, `deploy/`) informa inicio y fin si tiene `FEEDBACK_API_URL`, `FEEDBACK_EMAIL`
y `FEEDBACK_PASSWORD`.

## Avisos al teléfono

Llega una notificación push a los equipos de los admins cuando hay un plan o preguntas, cuando un desarrollo
queda para revisar, cuando se mergea a `main` (o no se puede) y cuando falla el análisis o el desarrollo.
Se activa una vez por equipo, con **Activar notificaciones** en `/oficina` (en iPhone, con la app agregada a la
pantalla de inicio). Las claves VAPID las genera el backend y quedan en la base.
