# Stack traces legíveis em produção
-keepattributes SourceFile,LineNumberTable

# kotlinx.serialization (Backup, Importação/Exportação e Google Drive REST API v3)
# Preserva anotações como @JsonNames e garante retenção das classes @Serializable,
# seus Companion.serializer(...) e os serializers gerados ($$serializer) sob R8 full mode.
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-keep,includedescriptorclasses @kotlinx.serialization.Serializable class com.cristiano.flashlang.** {
    *** Companion;
}
-keep,includedescriptorclasses class com.cristiano.flashlang.**$Companion {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.cristiano.flashlang.**$$serializer {
    *;
}
