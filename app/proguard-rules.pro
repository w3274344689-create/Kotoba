# Keep Room generated database & entity classes (zero reflection elsewhere in Kotoba)
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Tighter DEX optimization & dead debug log removal for minimal release APK size
-allowaccessmodification
-repackageclasses 'k'
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
