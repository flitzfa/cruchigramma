# Cruchigramma ProGuard rules (R8 Release)
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod

# Domain models & kotlinx.serialization serializers
-keep class com.cruchigramma.app.model.** { *; }
-keepclassmembers class com.cruchigramma.app.model.** {
    *** Companion;
    *;
}
-keepclasseswithmembers class com.cruchigramma.app.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Arcade mini-games models & engines
-keep class com.cruchigramma.app.games.** { *; }
-keepclassmembers class com.cruchigramma.app.games.** {
    *** Companion;
    *;
}
-keepclasseswithmembers class com.cruchigramma.app.games.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room entities, DAOs & database
-keep class com.cruchigramma.app.data.local.** { *; }
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.**

# Crossword engine
-keep class com.cruchigramma.app.engine.** { *; }
