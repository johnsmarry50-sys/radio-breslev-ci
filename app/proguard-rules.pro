# Service de lecture et activité déclarés dans le manifeste
-keep class ci.radiobreslev.app.PlaybackService { *; }
-keep class ci.radiobreslev.app.MainActivity { *; }
-dontwarn org.slf4j.**
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
