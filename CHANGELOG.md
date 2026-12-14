# ChatLLM

## 0.2.0

- Identidad original, icono adaptativo vectorial y pantalla de inicio.
- Perfiles de proveedores cifrados, selector, adjuntos, copia y regeneración.
- Workspace privado, instrucciones importadas, herramientas MCP con aprobación y conexión local opcional a Hermes por WebSocket.
- Pruebas JVM de transporte y prueba instrumentada de navegación y chat.

# Changelog

Formato basado en [Keep a Changelog](https://keepachangelog.com/).

## [Unreleased]

### Added
- Investigación de proyectos de referencia (RikkaHub, Hermes Mobile de Hy4ri)
  y de la documentación oficial de Hermes Agent (Nous Research).
- Documento de arquitectura (`ARCHITECTURE.md`) con las decisiones de Fase 1:
  lenguaje/framework, protocolo de comunicación híbrido, persistencia,
  seguridad, reconexión y CI/CD.
- Estructura inicial del repositorio: `README.md`, `LICENSE` (AGPLv3),
  `NOTICE.md`, `CHANGELOG.md`.

### Added (Fase 3-6, en este commit)
- Proyecto Gradle completo (Kotlin + Compose + Material 3), con wrapper real
  (`gradlew`, `gradle-wrapper.jar`) generado con Gradle 8.14.3.
- Tema oscuro grafito + naranja (`ui/theme`), icono adaptativo provisional.
- Navegación con 5 secciones (bottom bar): Chat, Servicios, Skills y tareas,
  Logs, Ajustes (`ui/nav`).
- **Chat**: streaming real contra `v1/chat/completions` (SSE), historial
  persistido en Room, markdown (Markwon), cancelación de generación,
  reintento manual en error. (`ui/chat`, `data/ChatRepository.kt`,
  `data/remote/ChatStreamParser.kt`)
- **Servicios**: iniciar/detener/reiniciar y estado del gateway (PID, puerto,
  uptime) contra el dashboard REST real — sin dashboard configurado, estado
  explícito "no disponible" en vez de datos simulados. (`ui/services`)
- **Skills y tareas**: lista real de cron jobs y skills vía dashboard REST.
  (`ui/skills`)
- **Logs**: stream en vivo vía WebSocket JSON-RPC del gateway, con
  reconexión automática y backoff exponencial.
  (`data/ws/DashboardGatewayClient.kt`, `ui/logs`)
- **Ajustes**: edición del perfil de conexión (host, puertos, HTTPS/WSS),
  persistido cifrado con `EncryptedSharedPreferences` (AES-256-GCM).
  (`ui/settings`, `data/local/SecureProfileStore.kt`)
- GitHub Actions: `build.yml` (lint + APK debug en cada push/PR, APK release
  sin firmar en `main`) y `release.yml` (firma + publicación al taguear `v*`,
  con verificación de huella del certificado).
- Icono de app, `network_security_config.xml` (cleartext intencional para
  LAN, documentado), `proguard-rules.pro`.

### Known limitations / próximos pasos
- **No compilado ni probado todavía.** El entorno usado para escribir este
  código no tiene acceso a Maven Central/Google/Gradle Plugin Portal, así
  que no se pudo ejecutar `./gradlew assembleDebug` aquí. Falta verificar la
  build (en Termux, o dejando correr el GitHub Action) antes de confiar en
  que funciona.
- Resaltado de sintaxis en bloques de código (Markwon + Prism4j) no
  implementado — requiere un procesador de anotaciones aparte; por ahora
  el código se ve monoespaciado sin colores por lenguaje.
- El cambio de perfil de conexión en Ajustes no se refleja en caliente en
  pantallas ya abiertas (hay que volver a entrar a la pestaña).
- Sin tests automatizados todavía (Fase 7 pendiente).
- Sin firma de release configurada (requiere que el usuario genere un
  keystore propio y lo cargue como secret del repo).
- Pendiente: Fase 2 formal (mockups/capturas) — las pantallas ya existen en
  código pero no se generó una propuesta visual previa aparte.
