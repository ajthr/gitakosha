# Keep kotlinx.serialization generated serializers.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**

-keepclassmembers class org.gitakosha.android.data.** {
    *** Companion;
}
-keepclasseswithmembers class org.gitakosha.android.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Retrofit keeps its service interfaces through its own consumer rules.
