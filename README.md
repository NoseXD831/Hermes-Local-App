# ChatLLM

Cliente Android nativo para conversar con modelos de OpenRouter y servidores compatibles con OpenAI Chat Completions. Hermes Agent es una integración opcional. Android 8.0 o superior.

## Primera conversación

1. Toca **Elegir modelo → Configurar modelos** o **Configuración → Proveedores y modelos**.
2. Elige OpenRouter, OpenAI o Personalizado. Escribe la URL base con su versión, por ejemplo `https://openrouter.ai/api/v1`. La aplicación añade `/chat/completions`. Usa HTTPS fuera del dispositivo.
3. Introduce la clave cuando sea necesaria. Pulsa **Consultar modelos** o escribe el identificador exacto. Guarda un perfil por modelo.
4. Vuelve al chat y elige el perfil desde el encabezado. Los cambios de proveedor afectan al siguiente envío, incluido el historial del chat abierto. Inicia una conversación nueva para separar contextos.
5. El clip permite adjuntar una imagen PNG, JPEG o GIF de hasta 4 MiB a modelos de visión o incluir un archivo de texto UTF-8 de hasta 128 KiB. El texto se guarda en el historial. La imagen se transmite solo en ese turno. Al regenerar se sustituye la última respuesta sin reenviar imágenes.

## Herramientas

- **Workspace** guarda copias privadas de documentos seleccionados con Android. Permite exportarlas y eliminarlas con confirmación. No ejecuta comandos.
- **Skills** importa instrucciones de texto, incluido SKILL.md. Revísalas antes de activarlas. Se agregan como mensajes de sistema y pueden consumir contexto. No se instalan dependencias ni se ejecutan scripts o herramientas de Hermes.
- **Servidores MCP** acepta una URL Streamable HTTP de la versión 2025-06-18. Puede usar un token Bearer temporal. La aplicación lista herramientas y permite invocarlas manualmente con argumentos JSON. Cada llamada requiere confirmación. Verifica el servidor y los argumentos. No hay ejecución autónoma del modelo. Salir cierra la conexión.
- **Integraciones → Hermes Agent** permite conectar con `hermes serve` en `127.0.0.1:9119`. Al entrar, pulsa Conectar para validar el WebSocket mediante session.list y consultar las Skills disponibles para importar como texto. Requiere el modo local que proporciona el token de sesión al cliente oficial. Las instalaciones que exigen tickets OAuth o contraseña no son compatibles con este adaptador. Al salir se desconecta. Los accesos al dashboard clásico y a `api-server` requieren servicios compatibles separados. No expongas los servicios locales a Internet.

## Compilación

Usa JDK 17 y Android SDK 35. Ejecuta `./gradlew testDebugUnitTest lintDebug assembleDebug`. Con un emulador de prueba limpio ejecuta `./gradlew connectedDebugAndroidTest`. Los tests de transporte usan MockWebServer y no necesitan claves reales. El trabajo local-provider del PR comprueba además inferencia en Ollama con smollm2:135m en el runner efímero, sin enviar datos de usuarios.

El APK de prueba se guarda en `app/build/outputs/apk/debug/`. La variante release requiere firma para instalarse. Mantén el mismo certificado y la misma variante para actualizar sin perder el historial. Las compilaciones debug de distintos runners pueden usar certificados diferentes.

Consulta [arquitectura](ARCHITECTURE.md), [cambios](CHANGELOG.md) y [atribuciones](NOTICE.md).
