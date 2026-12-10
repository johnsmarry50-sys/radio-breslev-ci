# Service de lecture et activité déclarés dans le manifeste
-keep class ci.radiobreslev.app.PlaybackService { *; }
-keep class ci.radiobreslev.app.MainActivity { *; }
-dontwarn org.slf4j.**
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
# Données hors ligne lues en JSON (org.json) : rien à garder de plus. Classes de pages (clés de navigation) :
-keepnames class ci.radiobreslev.app.ui.Page$** { *; }
