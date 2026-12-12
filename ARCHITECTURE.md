# Arquitectura de Hermes Local

Este documento registra las decisiones de arquitectura tomadas durante la Fase 1
(investigación) y sus motivos. Se actualiza a medida que el proyecto avanza.

## 1. Investigación previa

Se clonaron e inspeccionaron dos repositorios de referencia:

- **[RikkaHub](https://github.com/rikkahub/rikkahub)** — cliente Android nativo
  multi-provider de LLMs. Licencia **AGPLv3**. Aporta patrones de experiencia de
  chat (streaming, markdown, historial, selector de modelos) y arquitectura
  modular Kotlin/Compose.
- **[Hermes Mobile (Hy4ri)](https://github.com/Hy4ri/hermes-mobile)** — el
  cliente/administrador Android real para Hermes Agent de Nous Research
  (no existe una app oficial de NousResearch con ese nombre; este es el
  proyecto de la comunidad que cumple esa función). Licencia **Apache 2.0**.
  Aporta el patrón de administración completo: dashboard REST + WebSocket
  JSON-RPC 2.0, gestión de cron, skills, modelos, logs, procesos.

No se hizo fork de ninguno. Hermes Local es un proyecto independiente que se
inspira en ambos. Dado que RikkaHub es AGPLv3, **Hermes Local se publica bajo
AGPLv3** para poder adaptar libremente patrones y, si hace falta, fragmentos de
su implementación sin conflicto de licencias. El código de Hermes Mobile
(Apache 2.0) es compatible y reutilizable bajo los mismos términos.

## 2. Lenguaje y framework Android

**Decisión: Kotlin + Jetpack Compose + Material 3 (dark theme por defecto).**

Motivo: es el estándar actual para apps Android nativas, coincide con ambos
proyectos de referencia (evita reescribir patrones ya validados), y permite
theming dinámico (Material You) y dark mode nativo sin librerías externas.

## 3. Comunicación con Hermes Agent (híbrida)

Hermes Agent expone al menos dos superficies de integración documentadas:

1. **API HTTP compatible con OpenAI** (`hermes api-server`) — la que el
   usuario ya usa hoy para chat.
2. **Dashboard REST + WebSocket Gateway JSON-RPC 2.0** (`hermes dashboard`) —
   la que usa Hermes Mobile (Hy4ri) para administración completa (cron,
   skills, modelos, logs, procesos, kanban).

**Decisión: modelo híbrido.**

- El **chat** habla con el endpoint OpenAI-compatible — es el modo que el
  usuario ya tiene configurado y funcionando, no requiere cambios en su
  instalación de Hermes.
- La **administración** (iniciar/detener/reiniciar, monitoreo, logs, cron,
  skills) habla con el dashboard REST + WebSocket JSON-RPC cuando está
  activo. Si el dashboard no está corriendo, esas pantallas muestran un
  estado "no disponible" con instrucciones para activarlo
  (`hermes dashboard --host 127.0.0.1`), en vez de simular datos.

Motivo: no reinstala ni reconfigura innecesariamente la instalación existente
del usuario, cumple "no simules funcionalidades que Hermes no proporcione", y
no pierde ninguna de las dos capacidades pedidas.

## 4. Gestión de procesos y servicio auxiliar en Termux

**Decisión: ningún servicio auxiliar propio por ahora.**

El dashboard de Hermes Agent (`hermes dashboard`) ya expone todo lo necesario
para iniciar/detener/reiniciar y monitorear el proceso vía su propio API. No
se requiere un servicio Termux adicional ni Termux:Boot ni APKs de terceros,
cumpliendo la restricción del pedido original. Si en el futuro se detecta una
operación que el dashboard no cubre, se documentará aquí antes de añadir
cualquier componente nuevo.

## 5. Persistencia de datos

**Decisión: Room (SQLite) para historial de chat y sesiones**, siguiendo el
patrón validado en Hermes Mobile (`ChatMessageEntity` / `ChatMessageDao`).
Las credenciales de conexión (host, puerto, tokens) se guardan con
`EncryptedSharedPreferences` (AES-256-GCM), igual que en el repo de
referencia — nunca en texto plano ni en el repositorio.

## 6. Gestión de sesiones

**Decisión:** perfiles de conexión separados de los perfiles de Hermes
(igual que Hermes Mobile distingue `ServerStoreState` de `activeProfileId`).
Permite tener, por ejemplo, un perfil "Termux local" y otro remoto sin mezclar
credenciales ni estado.

## 7. Seguridad

- Ninguna API key, token o credencial se sube al repositorio (verificado con
  secret scanning en CI).
- Por defecto, Hermes Agent y su dashboard **no se exponen a Internet**: el
  modo soportado inicialmente es LAN local o túnel SSH, nunca un puerto
  abierto públicamente.
- No se ejecutan comandos arbitrarios desde la app: cada botón de
  administración mapea a una operación tipada y validada del contrato del
  gateway, nunca a un shell libre.
- Permisos de Android se limitan a los estrictamente necesarios (red local;
  notificaciones si se usan alertas de cron).

## 8. Reconexión

**Decisión:** reconexión automática con backoff exponencial para el
WebSocket del dashboard, siguiendo el patrón de `HermesWsClient` de Hermes
Mobile: singleton con guard de conexión, desconexión explícita al cerrar
sesión, reconexión tras login. Para el chat (API OpenAI-compatible), los
errores de red se exponen al usuario con reintento manual, ya que esa API no
mantiene conexión persistente.

## 9. Automatización de compilaciones (CI/CD)

**Decisión:** GitHub Actions con, como mínimo:

- Lint + compilación de debug APK en cada PR.
- Build de APK de release (sin firmar) en cada push a `main`.
- Firma de release y publicación como GitHub Release al taguear `v*`,
  siguiendo el patrón de `release.yml` de Hermes Mobile (verificación de
  huella del certificado antes de firmar).

## 10. Estado de este documento

Fase actual: **Fase 1 completada** (investigación + arquitectura). Las
decisiones aquí registradas son la base para la Fase 2 (propuesta visual) y
Fase 3 (estructura del repositorio), ya en curso.
