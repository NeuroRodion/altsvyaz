# Keep-правила для релизной сборки (R8 / ProGuard).

# --- Приложение и модели (org.json, без рефлексии, но сохраняем на всякий случай) ---
-keep class ru.neurorodion.altsvyaz.** { *; }
-keep class ru.neurorodion.altsvyaz.data.** { *; }
-keep class ru.neurorodion.altsvyaz.net.** { *; }
-keep class ru.neurorodion.altsvyaz.push.** { *; }
-keep class ru.neurorodion.altsvyaz.ui.** { *; }

# Компоненты Android (Activity, Service, Receiver, Application) не вырезать.
-keep public class * extends android.app.Application
-keep public class * extends android.app.Activity
-keep public class * extends android.app.Service
-keep public class * extends android.content.BroadcastReceiver
-keep public class * extends android.content.ContentProvider

# --- org.json (используется в net/Json.kt и NetworkRepository) ---
-keep class org.json.** { *; }
-dontwarn org.json.**

# --- Kotlin ---
-keep class kotlin.Metadata { *; }
-keepclassmembers class **$WhenMappings { *; }
-keepclassmembers class kotlin.Metadata {
    public <methods>;
}
-dontwarn kotlin.**

# --- Compose ---
-keep class androidx.compose.** { *; }
-dontwarn androidx.compose.**

# --- Retrofit / OkHttp / Gson / Kotlinx Serialization ---
# В проекте эти библиотеки сейчас не подключены (сеть на HttpURLConnection + org.json),
# но правила оставлены, чтобы при их добавлении релиз не ломался.
-keepattributes Signature, InnerClasses, EnclosingMethod, *Annotation*, Exceptions
-keep class retrofit2.** { *; }
-dontwarn retrofit2.**
-keep class okhttp3.** { *; }
-dontwarn okhttp3.**
-keep class okio.** { *; }
-dontwarn okio.**
-keep class com.google.gson.** { *; }
-dontwarn com.google.gson.**
-keep class kotlinx.serialization.** { *; }
-dontwarn kotlinx.serialization.**
-keepclassmembers class * {
    @retrofit2.http.* <methods>;
}

# --- CameraX / ML Kit / ZXing ---
-keep class androidx.camera.** { *; }
-dontwarn androidx.camera.**
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**
-keep class com.google.zxing.** { *; }
-dontwarn com.google.zxing.**
