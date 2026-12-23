# ProGuard / R8 rules for Meyar Pro

# Preserve BuildConfig fields used by Supabase and license verification
-keep class com.meyarpro.app.BuildConfig { *; }

# Keep Room entities, DAOs, TypeConverters, and database implementation
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class com.meyarpro.app.data.** { *; }
-keep class com.meyarpro.app.data.MoneyConverters { *; }
-dontwarn androidx.room.paging.**

# Keep ML Kit barcode scanning & ZXing
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**
-keep class com.google.zxing.** { *; }
-dontwarn com.google.zxing.**

# Keep WorkManager workers invoked via reflection
-keep class * extends androidx.work.CoroutineWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Keep crash stack trace line numbers readable
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
