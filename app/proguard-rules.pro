# Project-specific R8 rules. Libraries ship their own consumer rules.
# kotlinx.serialization: keep serializers of @Serializable classes (navigation routes, document model).
-keepattributes *Annotation*, InnerClasses
-keepclassmembers @kotlinx.serialization.Serializable class ** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
