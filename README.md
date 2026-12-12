# Hermes Local

Cliente y administrador móvil nativo para Android de un
[Hermes Agent](https://hermes-agent.nousresearch.com) autoalojado corriendo en
Termux.

> ⚠️ Proyecto en desarrollo activo. Ver [ARCHITECTURE.md](ARCHITECTURE.md) para
> las decisiones de diseño y [CHANGELOG.md](CHANGELOG.md) para el progreso.

## Qué es

Hermes Local combina:

- La experiencia de chat de un cliente LLM moderno (streaming, markdown,
  bloques de código, historial, selector de modelos).
- Administración real de tu Hermes Agent: iniciar/detener/reiniciar, estado
  del gateway, logs en vivo, cron jobs, skills y configuraciones.
- Identidad visual propia: tema oscuro, grafito, detalles naranja.

No es un fork de ningún proyecto existente. Se desarrolló investigando
[RikkaHub](https://github.com/rikkahub/rikkahub) (experiencia de chat) y
[Hermes Mobile de Hy4ri](https://github.com/Hy4ri/hermes-mobile)
(administración real de Hermes Agent, el proyecto de la comunidad que cubre
ese rol — no existe una app oficial de ese nombre publicada por Nous
Research).

## Requisitos

- Hermes Agent instalado y corriendo en Termux (no se incluye ni se
  reinstala — usa tu instalación existente).
- Tu teléfono y el host de Termux en la misma red local (o un túnel SSH).

## Estado del proyecto

Ver [CHANGELOG.md](CHANGELOG.md).

## Licencia

[GNU AGPLv3](LICENSE). Ver también [NOTICE.md](NOTICE.md) para atribución de
proyectos de referencia.
