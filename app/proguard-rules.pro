# Reglas mínimas; Markwon, Retrofit/OkHttp y Room traen sus propias reglas consumer-rules.
# Mantener la serialización de los DTOs de Hermes Agent (kotlinx.serialization usa
# reflexión de metadatos de Kotlin que R8 puede descartar si no se protege).
-keepattributes *Annotation*
-keep,allowobfuscation,allowshrinking class com.hermeslocal.app.data.model.** { *; }
-keep,allowobfuscation,allowshrinking class com.hermeslocal.app.data.remote.** { *; }
