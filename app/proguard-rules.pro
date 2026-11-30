# ── kotlinx.serialization ─────────────────────────────────────────────
# Ajustes, temas, distribuciones, copias de seguridad y rutas de navegación son @Serializable.
# Los serializadores se generan al compilar (sin reflexión), pero R8 debe conservar el acceso a ellos.
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers @kotlinx.serialization.Serializable class com.polyznasilovante.** {
    *** Companion;
    *** INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class com.polyznasilovante.**$Companion {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.polyznasilovante.**$$serializer { *; }

# ── Recursos Java ─────────────────────────────────────────────────────
# layouts/*.json y unicode/*.json viajan como recursos Java de los módulos JVM:
# AGP los empaqueta en el APK y R8 no los elimina; no hace falta ninguna regla.

# Room, Hilt, Compose, DataStore, Coil y emoji2 traen sus propias reglas (consumer rules).
