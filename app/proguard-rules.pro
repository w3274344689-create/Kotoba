# Keep Room generated database & entity classes
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**
-keepclassmembers class com.kotoba.app.data.** { *; }
